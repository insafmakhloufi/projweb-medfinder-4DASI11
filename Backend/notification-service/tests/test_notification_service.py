"""Tests sans MongoDB, RabbitMQ, Eureka ni Keycloak : la base est simulée et les jetons sont signés ici."""
import sys
import time
from pathlib import Path

import httpx
import jwt
import mongomock
import pymongo
import pytest
from cryptography.hazmat.primitives.asymmetric import rsa

sys.path.insert(0, str(Path(__file__).parent.parent))
pymongo.MongoClient = mongomock.MongoClient

import config  # noqa: E402
import database  # noqa: E402
import events  # noqa: E402
import main  # noqa: E402
import pharmacies  # noqa: E402
import security  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402

KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)
PHARMACY = {"id": 1, "name": "Pharmacie Centrale", "pharmacistUsername": "pharmacien1"}
api = TestClient(main.app)


@pytest.fixture(autouse=True)
def setup(monkeypatch):
    for name in ("notifications", "conversations", "messages", "events", "pharmacies"):
        database.db[name].drop()
    database.create_indexes()
    signing_key = type("SigningKey", (), {"key": KEY.public_key()})()
    monkeypatch.setattr(security.jwk_client, "get_signing_key_from_jwt", lambda token: signing_key)

    async def pharmacy_service(path, token):
        answers = {"/api/v1/pharmacies": [PHARMACY], "/api/v1/pharmacies/1": PHARMACY}
        request = httpx.Request("GET", "http://pharmacy-service" + path)
        return httpx.Response(200 if path in answers else 404, json=answers.get(path), request=request)

    monkeypatch.setattr(pharmacies, "_get", pharmacy_service)


def token(username, role, issuer=config.KEYCLOAK_ISSUER, seconds=60, key=KEY):
    claims = {"iss": issuer, "exp": int(time.time()) + seconds, "preferred_username": username,
              "realm_access": {"roles": [role]}}
    return {"Authorization": "Bearer " + jwt.encode(claims, key, algorithm="RS256")}


PATIENT, PHARMACIST, ADMIN = token("patient1", "PATIENT"), token("pharmacien1", "PHARMACIST"), token("admin1", "ADMIN")


def reservation(action, event_id="e1"):
    events.handle("reservation." + action, {
        "eventId": event_id, "eventType": "reservation." + action, "source": "reservation-service",
        "reservationId": 7, "patientUsername": "patient1", "pharmacyId": 1, "pharmacyName": "Pharmacie Centrale"})


def test_invalid_tokens_are_refused():
    other_key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    url = "/api/v1/notifications"
    assert api.get(url).status_code == 401
    assert api.get(url, headers={"Authorization": "Bearer abc"}).status_code == 401
    assert api.get(url, headers=token("patient1", "PATIENT", seconds=-10)).status_code == 401
    assert api.get(url, headers=token("patient1", "PATIENT", issuer="http://autre")).status_code == 401
    assert api.get(url, headers=token("patient1", "PATIENT", key=other_key)).status_code == 401
    assert api.get("/api/v1/notifications/hello").status_code == 200
    assert api.get("/actuator/health").json() == {"status": "UP"}


def test_patient_is_notified_and_marks_as_read():
    reservation("ready")
    [notification] = api.get("/api/v1/notifications", headers=PATIENT).json()
    assert notification["title"] == "Réservation prête"
    assert "Pharmacie Centrale" in notification["message"]
    assert api.get("/api/v1/notifications", headers=PHARMACIST).json() == []

    url = "/api/v1/notifications/" + notification["id"]
    assert api.patch(url, headers=PHARMACIST).status_code == 404
    assert api.patch(url, headers=PATIENT).json()["read"] is True
    assert api.get("/api/v1/notifications?read=false", headers=PATIENT).json() == []
    assert api.delete(url, headers=PATIENT).status_code == 204
    assert api.delete(url, headers=PATIENT).status_code == 404


def test_pharmacist_receives_notifications_of_his_pharmacy():
    reservation("created")
    assert api.get("/api/v1/notifications", headers=token("pharmacien2", "PHARMACIST")).json() == []
    [notification] = api.get("/api/v1/notifications", headers=PHARMACIST).json()
    assert notification["message"] == "patient1 a envoyé la réservation n°7."
    assert api.patch("/api/v1/notifications", headers=PHARMACIST).status_code == 204
    assert api.get("/api/v1/notifications?read=false", headers=PHARMACIST).json() == []


def test_same_event_is_handled_once():
    reservation("ready")
    reservation("ready")
    assert len(api.get("/api/v1/notifications", headers=PATIENT).json()) == 1
    assert len(api.get("/api/v1/events", headers=ADMIN).json()) == 1


def test_alert_and_pharmacy_events():
    events.handle("alert.triggered", {"eventId": "a1", "eventType": "alert.triggered", "patientUsername": "patient1",
                                      "medicineName": "Ventoline 100 µg", "pharmacyId": 1})
    assert "Ventoline" in api.get("/api/v1/notifications", headers=PATIENT).json()[0]["message"]
    # pharmacy-service n'envoie pas d'eventId
    created = {"eventType": "pharmacy.created", "source": "pharmacy-service", "pharmacyId": 9, "pharmacyName": "Pharmacie Test",
               "city": "Tunis", "active": False, "pharmacistUsername": "pharmacien2"}
    events.handle("pharmacy.created", created)
    assert api.get("/api/v1/notifications", headers=ADMIN).json()[0]["title"] == "Pharmacie à valider"
    events.handle("pharmacy.validated", {**created, "eventType": "pharmacy.validated", "active": True})
    validated = api.get("/api/v1/notifications", headers=token("pharmacien2", "PHARMACIST")).json()
    assert validated[0]["title"] == "Pharmacie validée"


def test_conversation_between_patient_and_pharmacist():
    body = {"pharmacyId": 1, "content": "Bonjour"}
    conversation = api.post("/api/v1/conversations", json=body, headers=PATIENT)
    assert conversation.status_code == 201
    assert conversation.json()["pharmacistUsername"] == "pharmacien1"
    # deuxième message : même conversation
    again = api.post("/api/v1/conversations", json=body, headers=PATIENT).json()
    assert again["id"] == conversation.json()["id"]

    url = f"/api/v1/conversations/{again['id']}/messages"
    assert api.get("/api/v1/conversations", headers=PHARMACIST).json()[0]["unread"] == 2
    assert [m["content"] for m in api.get(url, headers=PHARMACIST).json()] == ["Bonjour", "Bonjour"]
    assert api.get("/api/v1/conversations", headers=PHARMACIST).json()[0]["unread"] == 0
    assert api.post(url, json={"content": "Oui, ouvert"}, headers=PHARMACIST).status_code == 201
    last = api.get("/api/v1/notifications", headers=PATIENT).json()[0]
    assert last["message"] == "Pharmacie Centrale vous a écrit."
    assert last["conversationId"] == again["id"]

    assert api.get(url, headers=token("patient2", "PATIENT")).status_code == 403
    assert api.post(url, json={"content": "  "}, headers=PATIENT).status_code == 422
    assert api.get("/api/v1/conversations/inconnu/messages", headers=PATIENT).status_code == 404


def test_conversation_errors(monkeypatch):
    body = {"pharmacyId": 1, "content": "Bonjour"}
    assert api.post("/api/v1/conversations", json=body, headers=PHARMACIST).status_code == 403
    assert api.post("/api/v1/conversations", json={**body, "pharmacyId": 99}, headers=PATIENT).status_code == 404

    async def down(path, token):
        raise ConnectionError("arrêté")

    monkeypatch.setattr(pharmacies, "_get", down)
    assert api.post("/api/v1/conversations", json=body, headers=PATIENT).status_code == 503
    # pharmacie déjà connue : la messagerie marche même si MS1 est arrêté
    pharmacies.remember(1, "Pharmacie Centrale", "pharmacien1")
    assert api.post("/api/v1/conversations", json=body, headers=PATIENT).status_code == 201


def test_dashboard_is_for_admin_only():
    reservation("created", "e1")
    reservation("accepted", "e2")
    events.handle("stock.replenished", {"eventId": "s1", "type": "stock.replenished", "stockId": 3})
    assert api.get("/api/v1/statistics", headers=PATIENT).status_code == 403
    assert api.get("/api/v1/events", headers=PHARMACIST).status_code == 403
    stats = api.get("/api/v1/statistics", headers=ADMIN).json()
    assert stats["events"] == 3 and stats["notifications"] == 2
    assert stats["eventsByType"]["reservation.created"] == 1
    [event] = api.get("/api/v1/events?type=stock.replenished", headers=ADMIN).json()
    assert event["source"] == "stock-service" and event["payload"]["stockId"] == 3
