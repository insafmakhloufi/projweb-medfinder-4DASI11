"""Accès à MongoDB : une collection par classe du diagramme, plus un annuaire local des pharmacies."""
from datetime import datetime, timezone

from bson import ObjectId
from bson.errors import InvalidId
from pymongo import ASCENDING, DESCENDING, MongoClient

import config

# tz_aware : les dates sont relues en UTC. La connexion se fait à la première requête.
client = MongoClient(config.MONGO_URL, tz_aware=True, serverSelectionTimeoutMS=5000)
db = client[config.MONGO_DB]


def create_indexes() -> None:
    db.notifications.create_index([("recipient", ASCENDING), ("createdAt", DESCENDING)])
    db.messages.create_index([("conversationId", ASCENDING), ("sentAt", ASCENDING)])
    # un seul fil de discussion par patient et par pharmacie
    db.conversations.create_index([("patientUsername", ASCENDING), ("pharmacyId", ASCENDING)], unique=True)
    db.events.create_index([("receivedAt", DESCENDING)])


def now() -> datetime:
    return datetime.now(timezone.utc)


def object_id(value: str) -> ObjectId | None:
    try:
        return ObjectId(value)
    except InvalidId:
        return None


def to_api(document: dict) -> dict:
    """_id (ObjectId) devient id (texte)."""
    result = dict(document)
    result["id"] = str(result.pop("_id"))
    return result


def add_notification(recipient: str | None, type_: str, title: str, message: str,
                     pharmacy_id: int | None = None, conversation_id: str | None = None) -> None:
    """recipient None : destinée au pharmacien de pharmacy_id, retrouvé quand il se connecte."""
    db.notifications.insert_one({
        "recipient": recipient,
        "pharmacyId": pharmacy_id,
        "conversationId": conversation_id,
        "type": type_,
        "title": title,
        "message": message,
        "read": False,
        "createdAt": now(),
    })
