"""Configuration lue dans les variables d'environnement (valeurs par défaut : tout sur le PC)."""
import os

PORT = int(os.getenv("PORT", "8085"))
EUREKA_URL = os.getenv("EUREKA_URL", "http://localhost:8761/eureka")
# Nom donné à Eureka : la Gateway appelle le service à cette adresse
INSTANCE_HOST = os.getenv("INSTANCE_HOST", "localhost")

MONGO_URL = os.getenv("MONGO_URL", "mongodb://localhost:27017")
MONGO_DB = os.getenv("MONGO_DB", "notification_db")

RABBITMQ_URL = os.getenv("RABBITMQ_URL", "amqp://guest:guest@localhost:5672/")
RABBITMQ_EXCHANGE = os.getenv("RABBITMQ_EXCHANGE", "medfinder.events")
RABBITMQ_QUEUE = os.getenv("RABBITMQ_QUEUE", "medfinder.notification.events")

# Doit être égal au claim iss du jeton
KEYCLOAK_ISSUER = os.getenv("KEYCLOAK_ISSUER", "http://localhost:8180/realms/medfinder")
KEYCLOAK_JWK_SET_URI = os.getenv("KEYCLOAK_JWK_SET_URI", KEYCLOAK_ISSUER + "/protocol/openid-connect/certs")
