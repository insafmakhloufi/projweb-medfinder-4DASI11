"""Annuaire local : quelle pharmacie appartient à quel pharmacien ? Source : pharmacy-service (MS1)."""
import logging
import random

import httpx
from fastapi import HTTPException
from py_eureka_client import eureka_client

from database import db

logger = logging.getLogger("notification-service")


async def _get(path: str, token: str) -> httpx.Response:
    """Appel synchrone vers MS1, trouvé par son nom dans Eureka, avec le jeton de l'utilisateur."""
    client = eureka_client.get_client()
    application = client.applications.get_application("PHARMACY-SERVICE") if client else None
    if application is None or not application.up_instances:
        raise ConnectionError("pharmacy-service est absent d'Eureka")
    instance = random.choice(application.up_instances)  # répartition de charge simple
    async with httpx.AsyncClient(timeout=4) as http:
        return await http.get(f"http://{instance.ipAddr}:{instance.port.port}{path}",
                              headers={"Authorization": f"Bearer {token}"})


def remember(pharmacy_id: int, name: str | None, pharmacist: str | None) -> None:
    db.pharmacies.update_one({"_id": pharmacy_id}, {"$set": {"name": name, "pharmacist": pharmacist}}, upsert=True)


async def find(pharmacy_id: int, token: str) -> dict:
    """Pharmacie demandée à MS1 ; si MS1 est en panne, la dernière version connue."""
    try:
        response = await _get(f"/api/v1/pharmacies/{pharmacy_id}", token)
        if response.status_code == 404:
            raise HTTPException(404, f"Pharmacie introuvable : id={pharmacy_id}")
        data = response.raise_for_status().json()
        remember(data["id"], data.get("name"), data.get("pharmacistUsername"))
    except (httpx.HTTPError, ConnectionError) as ex:
        logger.warning("pharmacy-service indisponible : %s", ex)
    pharmacy = db.pharmacies.find_one({"_id": pharmacy_id})
    if pharmacy is None or not pharmacy.get("pharmacist"):
        raise HTTPException(503, "pharmacy-service est indisponible, réessayez plus tard.")
    return pharmacy


async def claim_notifications(username: str, token: str) -> None:
    """Donne au pharmacien les notifications arrivées pour ses pharmacies."""
    waiting = db.notifications.distinct("pharmacyId", {"recipient": None})
    if not waiting:
        return
    try:
        response = await _get("/api/v1/pharmacies", token)
        for data in response.raise_for_status().json():
            remember(data["id"], data.get("name"), data.get("pharmacistUsername"))
    except (httpx.HTTPError, ConnectionError) as ex:
        logger.warning("pharmacy-service indisponible, annuaire local utilisé : %s", ex)
    mine = [p["_id"] for p in db.pharmacies.find({"pharmacist": username, "_id": {"$in": waiting}})]
    db.notifications.update_many({"recipient": None, "pharmacyId": {"$in": mine}}, {"$set": {"recipient": username}})
