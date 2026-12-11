import logging
from contextlib import asynccontextmanager
from fastapi import FastAPI

from app import services
from app.config import settings
from app.database import SessionLocal, init_db
from app.eureka_client import eureka_client
from app.rabbitmq import (
    ROUTING_CONVENTION_VALIDEE,
    ROUTING_EVENEMENT_ANNULE,
    ROUTING_EVENEMENT_CREE,
    rabbitmq_manager,
)
from app.routers import emprunts, equipements, stands

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s %(levelname)s [%(name)s] %(message)s",
)
logger = logging.getLogger("logistique.main")


def _wrap_db_handler(handler):
    def _runner(payload: dict) -> None:
        db = SessionLocal()
        try:
            handler(db, payload)
        finally:
            db.close()

    return _runner


@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("Démarrage du microservice %s...", settings.app_name)
    init_db()
    if settings.seed_demo_data:
        db = SessionLocal()
        try:
            services.seed_initial_data(db)
        finally:
            db.close()

    rabbitmq_manager.start_consumers(
        {
            ROUTING_CONVENTION_VALIDEE: _wrap_db_handler(services.handle_convention_validee),
            ROUTING_EVENEMENT_CREE: _wrap_db_handler(services.handle_evenement_cree),
            ROUTING_EVENEMENT_ANNULE: _wrap_db_handler(services.handle_evenement_annule),
        }
    )
    await eureka_client.start()

    yield

    logger.info("Arrêt du microservice %s...", settings.app_name)
    await eureka_client.stop()
    rabbitmq_manager.stop_consumers()


app = FastAPI(
    title="API Logistique & Équipements",
    description=(
        "Microservice polyglotte (Python / FastAPI + PostgreSQL) — Équipe Warriors. "
        "Gestion du stock matériel partagé (kits IoT, micros, projecteurs), "
        "demandes d'emprunt/restitution et affectation des stands sponsors."
    ),
    version="1.0.0",
    lifespan=lifespan,
)

app.include_router(equipements.router)
app.include_router(emprunts.router)
app.include_router(stands.router)


@app.get("/actuator/health", tags=["Santé"], summary="Healthcheck (Eureka / Monitoring)")
@app.get("/api/logistique/health", tags=["Santé"], summary="Healthcheck via API Gateway")
def health():
    return {"status": "UP", "service": settings.app_name}


@app.get("/actuator/info", tags=["Santé"], summary="Informations du service")
def info():
    return {
        "app": settings.app_name,
        "stack": "Python / FastAPI / SQLAlchemy / PostgreSQL",
        "equipe": "Warriors",
    }
