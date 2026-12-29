"""RabbitMQ : chaque événement reçu est journalisé (EventLog), puis transformé en notification."""
import asyncio
import json
import logging

import aio_pika
from pymongo.errors import DuplicateKeyError

import config
from database import add_notification, db, now
from pharmacies import remember

logger = logging.getLogger("notification-service")

ROUTING_KEYS = ["pharmacy.#", "stock.#", "reservation.#", "alert.#"]

# événement : (titre, message) envoyés au patient
PATIENT_MESSAGES = {
    "reservation.accepted": ("Réservation acceptée", "{pharmacy} a accepté votre réservation n°{id}."),
    "reservation.refused": ("Réservation refusée", "{pharmacy} a refusé votre réservation n°{id}."),
    "reservation.ready": ("Réservation prête", "Votre réservation n°{id} vous attend : {pharmacy}. Présentez votre code."),
    "reservation.picked_up": ("Réservation retirée", "Votre réservation n°{id} a été retirée. Merci !"),
    "reservation.expired": ("Réservation expirée", "Votre réservation n°{id} a expiré, elle est annulée."),
}
# événement : (titre, message) envoyés au pharmacien
PHARMACIST_MESSAGES = {
    "reservation.created": ("Nouvelle réservation", "{patient} a envoyé la réservation n°{id}."),
    "reservation.updated": ("Réservation modifiée", "{patient} a modifié la réservation n°{id}."),
    "reservation.cancelled": ("Réservation annulée", "{patient} a annulé la réservation n°{id}."),
}


def handle(routing_key: str, payload: dict) -> None:
    event_type = payload.get("eventType") or payload.get("type") or routing_key
    event = {
        "eventType": event_type,
        "source": payload.get("source") or routing_key.split(".")[0] + "-service",
        "payload": payload,
        "receivedAt": now(),
    }
    # RabbitMQ peut livrer deux fois le même message : eventId sert alors de clé unique
    if payload.get("eventId"):
        event["_id"] = payload["eventId"]
    try:
        db.events.insert_one(event)
    except DuplicateKeyError:
        logger.info("Événement déjà traité : %s", payload["eventId"])
        return
    notify(event_type, payload)


def notify(event_type: str, payload: dict) -> None:
    pharmacy_id = payload.get("pharmacyId")
    pharmacy = payload.get("pharmacyName") or f"la pharmacie n°{pharmacy_id}"
    values = {"id": payload.get("reservationId"), "patient": payload.get("patientUsername"), "pharmacy": pharmacy}

    if event_type in PATIENT_MESSAGES:
        title, message = PATIENT_MESSAGES[event_type]
        message = message.format(**values)
        add_notification(payload.get("patientUsername"), event_type, title, message[0].upper() + message[1:])
    elif event_type in PHARMACIST_MESSAGES:
        title, message = PHARMACIST_MESSAGES[event_type]
        add_notification(None, event_type, title, message.format(**values), pharmacy_id=pharmacy_id)
    elif event_type == "alert.triggered":
        add_notification(payload.get("patientUsername"), event_type, "Retour en stock",
                         f"{payload.get('medicineName')} est de nouveau disponible, pharmacie n°{pharmacy_id}.")
    elif event_type.startswith("pharmacy.") and pharmacy_id is not None:
        remember(pharmacy_id, payload.get("pharmacyName"), payload.get("pharmacistUsername"))
        if event_type == "pharmacy.created" and not payload.get("active"):
            add_notification("role:ADMIN", event_type, "Pharmacie à valider",
                             f"{pharmacy} ({payload.get('city')}) attend votre validation.")
        elif event_type == "pharmacy.validated":
            add_notification(payload.get("pharmacistUsername"), event_type, "Pharmacie validée",
                             f"{pharmacy} est maintenant visible par les patients.")
        elif event_type == "pharmacy.deactivated":
            add_notification(payload.get("pharmacistUsername"), event_type, "Pharmacie désactivée",
                             f"{pharmacy} n'est plus visible par les patients.")


async def consume() -> None:
    """Tourne en arrière-plan ; si RabbitMQ est arrêté, réessaie toutes les 5 secondes."""
    while True:
        try:
            connection = await aio_pika.connect_robust(config.RABBITMQ_URL)
            async with connection:
                channel = await connection.channel()
                exchange = await channel.declare_exchange(config.RABBITMQ_EXCHANGE, aio_pika.ExchangeType.TOPIC,
                                                          durable=True)
                queue = await channel.declare_queue(config.RABBITMQ_QUEUE, durable=True)
                for key in ROUTING_KEYS:
                    await queue.bind(exchange, routing_key=key)
                logger.info("Connecté à RabbitMQ")
                async with queue.iterator() as messages:
                    async for message in messages:
                        # requeue=False : un message illisible ne bloque pas les suivants
                        async with message.process(requeue=False, ignore_processed=True):
                            try:
                                payload = json.loads(message.body)
                                logger.info("Événement reçu : %s", message.routing_key)
                                await asyncio.to_thread(handle, message.routing_key, payload)
                            except Exception:
                                logger.exception("Événement ignoré : %s", message.routing_key)
        except asyncio.CancelledError:
            raise
        except Exception as ex:
            logger.warning("RabbitMQ indisponible (%s), nouvel essai dans 5 s", ex)
            await asyncio.sleep(5)
