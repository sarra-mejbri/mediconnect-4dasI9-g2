"""MS7 - Prediction et recommandation (service commun, Python / FastAPI).
Lancement : uvicorn app.main:app --port 8087"""
import threading
from contextlib import asynccontextmanager

import py_eureka_client.eureka_client as eureka_client
from fastapi import FastAPI, HTTPException, Query

from app import config, consumer, database, prediction, synthetic


def _entrainer_en_fond():
    threading.Thread(target=prediction.entrainer, name="ms7-entrainement", daemon=True).start()


@asynccontextmanager
async def lifespan(app: FastAPI):
    # 1. Enregistrement dans Eureka (comme les services Spring)
    await eureka_client.init_async(
        eureka_server=config.EUREKA_URL,
        app_name=config.APP_NAME,
        instance_host=config.HOST_NAME,
        instance_port=config.PORT,
        health_check_url=f"http://{config.HOST_NAME}:{config.PORT}/actuator/health",
        status_page_url=f"http://{config.HOST_NAME}:{config.PORT}/docs",
    )
    # 2. Ecoute des evenements RabbitMQ
    consumer.demarrer()
    # 3. Entrainement des modeles sur l'historique deja stocke
    _entrainer_en_fond()
    yield
    await eureka_client.stop_async()


app = FastAPI(
    title="MS7 Prediction et recommandation",
    description="Service commun MediConnect (Python / FastAPI) : previsions a 7 jours et recommandations. "
                "Pour chaque besoin, plusieurs modeles sont compares par backtest et le meilleur est choisi.",
    version="2.0.0",
    openapi_url="/v3/api-docs",   # meme adresse que les services Spring (Swagger unifie de la Gateway)
    servers=[{"url": "/"}],
    lifespan=lifespan,
)


@app.get("/actuator/health", tags=["Supervision"])
def health():
    return {"status": "UP"}


# ------------------------------------------------------------------ previsions (tableau 19)
@app.get("/api/forecast/medications", tags=["Previsions"])
def forecast_medications(pharmacieId: int | None = None, medicamentId: int | None = None):
    """Demande prevue sur 7 jours, intervalle a 90 % et probabilite de rupture (appele aussi par MS1)."""
    resultats = prediction.prevision_medicaments(pharmacieId, medicamentId)
    if not resultats:
        raise HTTPException(status_code=404, detail="Aucune donnee pour ces criteres")
    return resultats


@app.get("/api/forecast/rooms", tags=["Previsions"])
def forecast_rooms(jours: int = Query(7, ge=1, le=30)):
    """Occupation prevue des chambres (admissions et sorties prevues)."""
    return prediction.prevision_chambres(jours)


@app.get("/api/recommendations/pharmacies", tags=["Recommandations"])
def recommend_pharmacies(medicamentId: int):
    """Pharmacies ou le medicament a le plus faible risque de rupture."""
    resultats = prediction.recommandation_pharmacies(medicamentId)
    if not resultats:
        raise HTTPException(status_code=404, detail="Aucune pharmacie alternative connue")
    return resultats


@app.get("/api/recommendations/restock", tags=["Recommandations"])
def recommend_restock(pharmacieId: int):
    """Quantites a commander pour couvrir 95 % des scenarios de demande sur 7 jours."""
    resultats = prediction.recommandation_reapprovisionnement(pharmacieId)
    if not resultats:
        raise HTTPException(status_code=404, detail="Aucun reapprovisionnement necessaire ou pharmacie inconnue")
    return resultats


@app.get("/api/forecast/adherence", tags=["Previsions"])
def forecast_adherence(patientId: str):
    """Observance d'un patient et risque d'oubli par heure de prise (evenements de MS4)."""
    return prediction.observance_patient(patientId)


# ------------------------------------------------------------------ modeles
@app.get("/api/models/metrics", tags=["Modeles"])
def models_metrics():
    """Comparaison des modeles candidats (backtest) et modele retenu pour chaque besoin."""
    return prediction.metriques()


@app.post("/api/models/retrain", tags=["Modeles"])
def models_retrain():
    """Reentraine tous les modeles sur les evenements stockes."""
    return prediction.entrainer()


# ------------------------------------------------------------------ demonstration
@app.post("/api/demo/seed", tags=["Demonstration"])
def seed(jours: int = Query(90, ge=60, le=365)):
    """Remplace l'historique de demonstration par un historique synthetique realiste, puis reentraine."""
    supprimes = database.supprimer_demo()
    crees = database.enregistrer_plusieurs(synthetic.generer(jours))
    return {"evenementsSupprimes": supprimes, "evenementsCrees": crees, "modeles": prediction.entrainer()}
