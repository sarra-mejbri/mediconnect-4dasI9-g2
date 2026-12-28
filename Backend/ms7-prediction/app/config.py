"""Configuration de MS7 (modifiable par variables d'environnement, utile pour Docker)."""
import os

APP_NAME = "ms7-prediction"
PORT = int(os.getenv("PORT", "8087"))
HOST_NAME = os.getenv("HOST_NAME", "localhost")

EUREKA_URL = os.getenv("EUREKA_URL", "http://localhost:8761/eureka")
MONGO_URL = os.getenv("MONGO_URL", "mongodb://localhost:27017")
MONGO_DB = os.getenv("MONGO_DB", "ms7_prediction")

RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_PORT = int(os.getenv("RABBITMQ_PORT", "5672"))
RABBITMQ_USER = os.getenv("RABBITMQ_USER", "guest")
RABBITMQ_PASSWORD = os.getenv("RABBITMQ_PASSWORD", "guest")

# Une queue par consommateur (voir Documentation/Communication.md) -> type d'evenement
QUEUES = {
    "reservationCreee.ms7": "ReservationCreee",      # MS1
    "stockFaible.ms7": "StockFaible",                # MS1
    "resultatDisponible.ms7": "ResultatDisponible",  # MS2
    "rendezVousReserve.ms7": "RendezVousReserve",    # MS3
    "rendezVousAnnule.ms7": "RendezVousAnnule",      # MS3
    "priseConfirmee.ms7": "PriseConfirmee",          # MS4
    "priseOubliee.ms7": "PriseOubliee",              # MS4
    "admissionCreee.ms7": "AdmissionCreee",          # MS6
    "sortieEnregistree.ms7": "SortieEnregistree",    # MS6
    "gardePlanifiee.ms7": "GardePlanifiee",          # MS5
}

# ---- Modeles ----
HORIZON_JOURS = 7           # previsions sur 7 jours
JOURS_TEST = 14             # backtest : 2 semaines de test (2 fenetres de 7 jours)
NIVEAU_SERVICE = 0.95       # reapprovisionnement : couvrir 95 % des scenarios de demande
CAPACITE_LITS = int(os.getenv("CAPACITE_LITS", "60"))  # capacite totale de l'hopital

# ---- Securite Keycloak (meme realm que la Gateway et les services Spring) ----
# Dans Docker : JWKS lu sur keycloak:8080 ; l'emetteur des jetons reste http://localhost:8180 (KC_HOSTNAME)
KEYCLOAK_ISSUER = os.getenv("KEYCLOAK_ISSUER_URI", "http://localhost:8180/realms/mediconnect")
KEYCLOAK_JWK_URI = os.getenv("KEYCLOAK_JWK_URI",
                             "http://localhost:8180/realms/mediconnect/protocol/openid-connect/certs")
