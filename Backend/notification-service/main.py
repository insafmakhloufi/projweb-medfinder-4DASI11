import asyncio
import json
import logging
import os
import urllib.error
import urllib.request
from contextlib import asynccontextmanager
from datetime import datetime, timezone

import aio_pika
import uvicorn
from fastapi import FastAPI, HTTPException, Request, Response
from pydantic import BaseModel
from py_eureka_client import eureka_client

PORT = int(os.getenv("PORT", "8085"))
EUREKA = os.getenv("EUREKA_URL", "http://localhost:8761/eureka")
RABBITMQ_URL = os.getenv("RABBITMQ_URL", "amqp://guest:guest@localhost:5672/")
RABBITMQ_EXCHANGE = os.getenv("RABBITMQ_EXCHANGE", "medfinder.events")
RABBITMQ_QUEUE = os.getenv("RABBITMQ_QUEUE", "medfinder.notification.events")
PHARMACY_SERVICE_URL = os.getenv("PHARMACY_SERVICE_URL", "http://localhost:8081")

logger = logging.getLogger("notification-service")


class Notification(BaseModel):
    id: int
    recipient: str
    message: str
    type: str
    read: bool
    createdAt: datetime


class Event(BaseModel):
    id: int
    type: str
    source: str
    createdAt: datetime


class Statistics(BaseModel):
    total: int
    read: int
    unread: int
    events: int


class ErrorResponse(BaseModel):
    detail: str


created_at = datetime(2025, 10, 1, tzinfo=timezone.utc)
notifications = [
    Notification(id=1, recipient="patient-1", message="Réservation confirmée",
                 type="reservation", read=False, createdAt=created_at),
    Notification(id=2, recipient="patient-2", message="Médicament disponible",
                 type="stock", read=False, createdAt=created_at),
    Notification(id=3, recipient="patient-1", message="Réservation retirée",
                 type="reservation", read=True, createdAt=created_at),
]
events = [
    Event(id=1, type="reservation_confirmed", source="reservation-service", createdAt=created_at),
    Event(id=2, type="stock_updated", source="stock-service", createdAt=created_at),
    Event(id=3, type="reservation_collected", source="reservation-service", createdAt=created_at),
]


async def consume_pharmacy_events():
    while True:
        try:
            connection = await aio_pika.connect_robust(RABBITMQ_URL)
            async with connection:
                channel = await connection.channel()
                exchange = await channel.declare_exchange(
                    RABBITMQ_EXCHANGE, aio_pika.ExchangeType.TOPIC, durable=True
                )
                queue = await channel.declare_queue(RABBITMQ_QUEUE, durable=True)
                await queue.bind(exchange, routing_key="pharmacy.#")
                await queue.bind(exchange, routing_key="stock.#")
                await queue.bind(exchange, routing_key="reservation.#")
                await queue.bind(exchange, routing_key="alert.#")

                async with queue.iterator() as queue_iter:
                    async for message in queue_iter:
                        async with message.process():
                            payload = json.loads(message.body.decode("utf-8"))
                            event_type = payload.get("eventType", message.routing_key)
                            source = payload.get("source", "unknown")
                            now = datetime.now(timezone.utc)

                            events.append(Event(
                                id=len(events) + 1,
                                type=event_type,
                                source=source,
                                createdAt=now,
                            ))

                            if event_type.startswith("pharmacy."):
                                recipient = "admin" if event_type == "pharmacy.created" else payload.get("pharmacistUsername", "pharmacist")
                                pharmacy_name = payload.get("pharmacyName", "Pharmacie")
                                notifications.append(Notification(
                                    id=len(notifications) + 1,
                                    recipient=recipient,
                                    message=f"[{event_type}] {pharmacy_name} ({payload.get('city', '')})",
                                    type="pharmacy",
                                    read=False,
                                    createdAt=now,
                                ))
        except asyncio.CancelledError:
            break
        except Exception as exc:
            logger.warning("RabbitMQ consumer error (%s), retrying in 5s...", exc)
            await asyncio.sleep(5)


@asynccontextmanager
async def lifespan(app: FastAPI):
    await eureka_client.init_async(
        eureka_server=EUREKA,
        app_name="notification-service",
        instance_id=f"notification-service:{PORT}",
        instance_host="localhost",
        instance_ip="127.0.0.1",
        instance_port=PORT,
        health_check_url=f"http://localhost:{PORT}/actuator/health",
        status_page_url=f"http://localhost:{PORT}/actuator/info",
    )
    consumer_task = asyncio.create_task(consume_pharmacy_events())
    try:
        yield
    finally:
        consumer_task.cancel()
        try:
            await consumer_task
        except asyncio.CancelledError:
            pass
        await eureka_client.stop_async()


app = FastAPI(
    title="Notification Service",
    version="1.0.0",
    description="MS5 - Notifications, evenements et statistiques",
    openapi_url="/v3/api-docs",
    docs_url="/swagger-ui.html",
    lifespan=lifespan,
)


@app.get("/api/v1/notifications/hello", tags=["Notifications"], summary="Identifier l’instance")
async def hello() -> dict[str, str]:
    return {"message": "hello I'm notification-service", "port": str(PORT)}


@app.get("/api/v1/notifications", tags=["Notifications"], summary="Lister les notifications")
async def list_notifications(read: bool | None = None) -> list[Notification]:
    return [notification for notification in notifications if read is None or notification.read == read]


@app.patch(
    "/api/v1/notifications/{id}",
    tags=["Notifications"],
    summary="Marquer une notification comme lue",
    responses={404: {"model": ErrorResponse, "description": "Notification introuvable"}},
)
async def mark_notification_read(id: int) -> Notification:
    for notification in notifications:
        if notification.id == id:
            notification.read = True
            return notification
    raise HTTPException(status_code=404, detail="Notification introuvable")


@app.patch(
    "/api/v1/notifications",
    tags=["Notifications"],
    summary="Marquer toutes les notifications comme lues",
    status_code=204,
    response_class=Response,
)
async def mark_all_notifications_read() -> Response:
    for notification in notifications:
        notification.read = True
    return Response(status_code=204)


@app.get("/api/v1/events", tags=["Événements"], summary="Lister les événements")
async def list_events(type: str | None = None) -> list[Event]:
    return [event for event in events if not type or event.type == type]


@app.get("/api/v1/statistics", tags=["Statistiques"], summary="Consulter les statistiques")
async def statistics() -> Statistics:
    total = len(notifications)
    read = sum(notification.read for notification in notifications)
    return Statistics(total=total, read=read, unread=total - read, events=len(events))


@app.get("/actuator/health", tags=["Actuator"], summary="Consulter l’état du service")
async def health() -> dict[str, str]:
    return {"status": "UP"}


@app.get("/actuator/info", tags=["Actuator"], summary="Identifier le service")
async def info() -> dict[str, dict[str, str]]:
    return {"app": {"name": "notification-service", "version": "1.0.0", "team": "GenerationZ"}}


def _fetch_pharmacy_sync(path: str, auth_header: str | None) -> dict:
    url = f"{PHARMACY_SERVICE_URL.rstrip('/')}{path}"
    headers = {"Accept": "application/json"}
    if auth_header:
        headers["Authorization"] = auth_header
    req = urllib.request.Request(url, headers=headers, method="GET")
    with urllib.request.urlopen(req, timeout=3.0) as resp:
        return json.loads(resp.read().decode("utf-8"))


@app.get(
    "/api/v1/notifications/sync/pharmacy-health",
    tags=["Communication Synchrone"],
    summary="Tester la communication synchrone MS5 -> MS1 (pharmacy-service)",
)
async def check_pharmacy_health_sync() -> dict:
    try:
        data = await asyncio.to_thread(_fetch_pharmacy_sync, "/api/v1/pharmacies/helloPH", None)
        return {
            "source": "notification-service",
            "target": "pharmacy-service",
            "communication": "SYNCHRONOUS (REST)",
            "status": "UP",
            "pharmacyServiceResponse": data,
        }
    except Exception as exc:
        return {
            "source": "notification-service",
            "target": "pharmacy-service",
            "communication": "SYNCHRONOUS (REST)",
            "status": "DEGRADED",
            "message": f"pharmacy-service indisponible: {exc}",
        }


@app.get(
    "/api/v1/notifications/pharmacy/{pharmacy_id}",
    tags=["Communication Synchrone"],
    summary="Récupérer une pharmacie depuis MS1 en synchrone (Conversation -> Pharmacy)",
)
async def get_pharmacy_sync(pharmacy_id: int, request: Request) -> dict:
    auth_header = request.headers.get("authorization")
    try:
        data = await asyncio.to_thread(_fetch_pharmacy_sync, f"/api/v1/pharmacies/{pharmacy_id}", auth_header)
        return {
            "source": "notification-service",
            "target": "pharmacy-service",
            "communication": "SYNCHRONOUS (REST)",
            "status": "OK",
            "pharmacy": data,
        }
    except urllib.error.HTTPError as exc:
        return {
            "source": "notification-service",
            "target": "pharmacy-service",
            "communication": "SYNCHRONOUS (REST)",
            "status": "DEGRADED",
            "pharmacyId": pharmacy_id,
            "httpStatus": exc.code,
            "message": f"Erreur HTTP {exc.code} lors de l'appel à pharmacy-service",
        }
    except Exception as exc:
        return {
            "source": "notification-service",
            "target": "pharmacy-service",
            "communication": "SYNCHRONOUS (REST)",
            "status": "DEGRADED",
            "pharmacyId": pharmacy_id,
            "message": f"pharmacy-service indisponible: {exc}",
        }


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=PORT)
