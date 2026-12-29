"""MS5 - Notifications, messagerie, journal d'événements et statistiques (FastAPI + MongoDB)."""
import asyncio
import logging
import socket
from contextlib import asynccontextmanager
from datetime import datetime

import uvicorn
from fastapi import Depends, FastAPI, HTTPException, Response
from pydantic import BaseModel, Field, field_validator
from py_eureka_client import eureka_client
from pymongo import ReturnDocument
from pymongo.errors import DuplicateKeyError, PyMongoError

import config
import pharmacies
from database import add_notification, create_indexes, db, now, object_id, to_api
from events import consume
from security import User, admin, current_user

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s : %(message)s")
logging.getLogger("httpx").setLevel(logging.WARNING)
logger = logging.getLogger("notification-service")


# ---------------------------------------------------------------- Modèles (diagramme de classes)
class Notification(BaseModel):
    id: str
    recipient: str
    type: str
    title: str
    message: str
    read: bool
    createdAt: datetime
    conversationId: str | None = None


class Conversation(BaseModel):
    id: str
    patientUsername: str
    pharmacistUsername: str
    pharmacyId: int
    pharmacyName: str | None = None
    lastMessageAt: datetime
    unread: int = 0


class Message(BaseModel):
    id: str
    conversationId: str
    sender: str
    content: str
    sentAt: datetime
    read: bool


class EventLog(BaseModel):
    id: str
    eventType: str
    source: str
    payload: dict
    receivedAt: datetime


class Statistics(BaseModel):
    notifications: int
    unread: int
    conversations: int
    messages: int
    events: int
    eventsByType: dict[str, int]


class MessageRequest(BaseModel):
    content: str = Field(max_length=1000, examples=["Bonjour, êtes-vous ouverts dimanche ?"])

    @field_validator("content")
    @classmethod
    def not_blank(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("content est obligatoire")
        return value.strip()


class ConversationRequest(MessageRequest):
    pharmacyId: int = Field(examples=[1])


class ErrorResponse(BaseModel):
    detail: str


# ---------------------------------------------------------------- Démarrage et arrêt
async def register_in_eureka() -> None:
    """Eureka peut démarrer après nous : on réessaie toutes les 5 secondes."""
    while True:
        try:
            await eureka_client.init_async(
                eureka_server=config.EUREKA_URL,
                app_name="notification-service",
                instance_id=f"notification-service:{config.PORT}",
                instance_host=config.INSTANCE_HOST,
                instance_ip=socket.gethostbyname(config.INSTANCE_HOST),
                instance_port=config.PORT,
                health_check_url=f"http://{config.INSTANCE_HOST}:{config.PORT}/actuator/health",
                status_page_url=f"http://{config.INSTANCE_HOST}:{config.PORT}/actuator/info",
            )
            logger.info("Enregistré dans Eureka")
            return
        except Exception as ex:
            logger.warning("Eureka indisponible (%s), nouvel essai dans 5 s", ex)
            await asyncio.sleep(5)


@asynccontextmanager
async def lifespan(_: FastAPI):
    await asyncio.to_thread(create_indexes)
    tasks = [asyncio.create_task(register_in_eureka()), asyncio.create_task(consume())]
    yield
    for task in tasks:
        task.cancel()
    await asyncio.gather(*tasks, return_exceptions=True)
    try:
        await eureka_client.stop_async()
    except Exception as ex:
        logger.warning("Désinscription d'Eureka impossible : %s", ex)


app = FastAPI(
    title="MedFinder — MS5 Notification Service API",
    version="2.0.0",
    description="Notifications, messagerie, journal des événements et statistiques.",
    openapi_url="/v3/api-docs",
    docs_url="/swagger-ui.html",
    lifespan=lifespan,
)


@app.exception_handler(PyMongoError)
async def mongo_unavailable(_, ex: PyMongoError):
    logger.error("MongoDB : %s", ex)
    return Response('{"detail":"La base de données est indisponible."}', 503, media_type="application/json")


def errors(*codes: int) -> dict:
    texts = {401: "Jeton absent ou invalide", 403: "Accès interdit", 404: "Ressource introuvable",
             503: "Service distant indisponible"}
    return {code: {"model": ErrorResponse, "description": texts[code]} for code in codes}


# ---------------------------------------------------------------- Notifications
def recipients(user: User) -> list[str]:
    return [user.username, "role:ADMIN"] if user.has_role("ADMIN") else [user.username]


@app.get("/api/v1/notifications/hello", tags=["Notifications"], summary="Vérifier que le service répond")
def hello() -> dict[str, str]:
    return {"message": "hello I'm notification-service", "port": str(config.PORT)}


@app.get("/api/v1/notifications", tags=["Notifications"], summary="Mes notifications, de la plus récente à la plus ancienne",
         responses=errors(401))
async def list_notifications(read: bool | None = None, user: User = Depends(current_user)) -> list[Notification]:
    if user.has_role("PHARMACIST"):
        await pharmacies.claim_notifications(user.username, user.token)
    query = {"recipient": {"$in": recipients(user)}}
    if read is not None:
        query["read"] = read
    return [to_api(n) for n in db.notifications.find(query).sort("createdAt", -1).limit(100)]


@app.patch("/api/v1/notifications/{id}", tags=["Notifications"], summary="Marquer une notification comme lue",
           responses=errors(401, 404))
def mark_read(id: str, user: User = Depends(current_user)) -> Notification:
    updated = db.notifications.find_one_and_update(
        {"_id": object_id(id), "recipient": {"$in": recipients(user)}}, {"$set": {"read": True}},
        return_document=ReturnDocument.AFTER)
    if updated is None:
        raise HTTPException(404, "Notification introuvable")
    return to_api(updated)


@app.patch("/api/v1/notifications", tags=["Notifications"], summary="Marquer toutes mes notifications comme lues",
           status_code=204, response_class=Response, responses=errors(401))
def mark_all_read(user: User = Depends(current_user)) -> None:
    db.notifications.update_many({"recipient": {"$in": recipients(user)}}, {"$set": {"read": True}})


@app.delete("/api/v1/notifications/{id}", tags=["Notifications"], summary="Supprimer une notification",
            status_code=204, response_class=Response, responses=errors(401, 404))
def delete_notification(id: str, user: User = Depends(current_user)) -> None:
    result = db.notifications.delete_one({"_id": object_id(id), "recipient": {"$in": recipients(user)}})
    if result.deleted_count == 0:
        raise HTTPException(404, "Notification introuvable")


# ---------------------------------------------------------------- Messagerie
def get_conversation(id: str, user: User) -> dict:
    """404 si elle n'existe pas, 403 si l'utilisateur n'y participe pas (diagramme de séquence)."""
    conversation = db.conversations.find_one({"_id": object_id(id)})
    if conversation is None:
        raise HTTPException(404, "Conversation introuvable")
    if user.username not in (conversation["patientUsername"], conversation["pharmacistUsername"]):
        raise HTTPException(403, "Vous ne participez pas à cette conversation.")
    return conversation


def view(conversation: dict, user: User) -> dict:
    result = to_api(conversation)
    result["unread"] = db.messages.count_documents(
        {"conversationId": result["id"], "sender": {"$ne": user.username}, "read": False})
    return result


def add_message(conversation: dict, sender: str, content: str) -> dict:
    conversation_id = str(conversation["_id"])
    message = {"conversationId": conversation_id, "sender": sender, "content": content, "sentAt": now(), "read": False}
    db.messages.insert_one(message)
    db.conversations.update_one({"_id": conversation["_id"]}, {"$set": {"lastMessageAt": message["sentAt"]}})
    from_patient = sender == conversation["patientUsername"]
    add_notification(conversation["pharmacistUsername"] if from_patient else conversation["patientUsername"],
                     "message.received", "Nouveau message",
                     f"{sender if from_patient else conversation['pharmacyName']} vous a écrit.",
                     conversation_id=conversation_id)
    return message


@app.get("/api/v1/conversations", tags=["Messagerie"], summary="Mes conversations", responses=errors(401))
def list_conversations(user: User = Depends(current_user)) -> list[Conversation]:
    query = {"$or": [{"patientUsername": user.username}, {"pharmacistUsername": user.username}]}
    return [view(c, user) for c in db.conversations.find(query).sort("lastMessageAt", -1)]


@app.post("/api/v1/conversations", tags=["Messagerie"], status_code=201, responses=errors(401, 403, 404, 503),
          summary="Écrire à une pharmacie (PATIENT) : ouvre la conversation, ou continue celle qui existe")
async def open_conversation(request: ConversationRequest, user: User = Depends(current_user)) -> Conversation:
    if not user.has_role("PATIENT"):
        raise HTTPException(403, "Réservé au rôle PATIENT")
    key = {"patientUsername": user.username, "pharmacyId": request.pharmacyId}
    conversation = db.conversations.find_one(key)
    if conversation is None:
        pharmacy = await pharmacies.find(request.pharmacyId, user.token)
        try:
            db.conversations.insert_one({**key, "pharmacistUsername": pharmacy["pharmacist"],
                                         "pharmacyName": pharmacy["name"], "lastMessageAt": now()})
        except DuplicateKeyError:
            pass  # créée au même moment par une autre requête
        conversation = db.conversations.find_one(key)
    add_message(conversation, user.username, request.content)
    return view(db.conversations.find_one(key), user)


@app.get("/api/v1/conversations/{id}/messages", tags=["Messagerie"], responses=errors(401, 403, 404),
         summary="Lire une conversation (marque les messages reçus comme lus)")
def list_messages(id: str, user: User = Depends(current_user)) -> list[Message]:
    get_conversation(id, user)
    db.messages.update_many({"conversationId": id, "sender": {"$ne": user.username}}, {"$set": {"read": True}})
    return [to_api(m) for m in db.messages.find({"conversationId": id}).sort("sentAt", 1)]


@app.post("/api/v1/conversations/{id}/messages", tags=["Messagerie"], status_code=201,
          summary="Répondre dans une conversation", responses=errors(401, 403, 404))
def send_message(id: str, request: MessageRequest, user: User = Depends(current_user)) -> Message:
    return to_api(add_message(get_conversation(id, user), user.username, request.content))


# ---------------------------------------------------------------- Tableau de bord (ADMIN)
@app.get("/api/v1/events", tags=["Tableau de bord"], summary="Journal des événements RabbitMQ (ADMIN)",
         responses=errors(401, 403))
def list_events(type: str | None = None, _: User = Depends(admin)) -> list[EventLog]:
    query = {"eventType": type} if type else {}
    return [to_api(e) for e in db.events.find(query).sort("receivedAt", -1).limit(100)]


@app.get("/api/v1/statistics", tags=["Tableau de bord"], summary="Statistiques (ADMIN)", responses=errors(401, 403))
def statistics(_: User = Depends(admin)) -> Statistics:
    by_type = db.events.aggregate([{"$group": {"_id": "$eventType", "count": {"$sum": 1}}}, {"$sort": {"count": -1}}])
    return Statistics(
        notifications=db.notifications.count_documents({}),
        unread=db.notifications.count_documents({"read": False}),
        conversations=db.conversations.count_documents({}),
        messages=db.messages.count_documents({}),
        events=db.events.count_documents({}),
        eventsByType={e["_id"]: e["count"] for e in by_type},
    )


# ---------------------------------------------------------------- Actuator (lu par Eureka)
@app.get("/actuator/health", tags=["Actuator"], summary="État du service")
def health() -> dict[str, str]:
    return {"status": "UP"}


@app.get("/actuator/info", tags=["Actuator"], summary="Informations sur le service")
def info() -> dict:
    return {"app": {"name": "notification-service", "version": app.version, "team": "GenerationZ",
                    "description": "MS5 - Notifications, messagerie et statistiques"}}


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=config.PORT)
