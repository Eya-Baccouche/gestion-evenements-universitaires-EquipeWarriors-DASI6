import os
from datetime import datetime, timedelta
from unittest.mock import patch

# Configuration isolée en mémoire pour les tests unitaires (aucun service externe requis)
os.environ["DATABASE_URL"] = "sqlite:///./test_logistique.db"
os.environ["EUREKA_ENABLED"] = "false"
os.environ["RABBITMQ_ENABLED"] = "false"
os.environ["SEED_DEMO_DATA"] = "false"

import pytest
from fastapi.testclient import TestClient

from app import services
from app.database import Base, SessionLocal, engine
from app.main import app


@pytest.fixture(autouse=True)
def reset_db():
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield
    Base.metadata.drop_all(bind=engine)


client = TestClient(app)


def test_health_and_openapi():
    res = client.get("/api/logistique/health")
    assert res.status_code == 200
    assert res.json()["status"] == "UP"

    spec = client.get("/openapi.json")
    assert spec.status_code == 200
    assert "/api/logistique/equipements" in spec.json()["paths"]


def test_equipement_crud_and_stock():
    created = client.post(
        "/api/logistique/equipements",
        json={
            "designation": "Kit Arduino Mega",
            "categorie": "IOT_ROBOTIQUE",
            "quantiteStock": 10,
        },
    )
    assert created.status_code == 201
    body = created.json()
    assert body["quantiteStock"] == 10
    assert body["quantiteDisponible"] == 10
    eq_id = body["id"]

    # Doublon -> 409 Conflict
    dup = client.post(
        "/api/logistique/equipements",
        json={"designation": "Kit Arduino Mega", "categorie": "IOT_ROBOTIQUE", "quantiteStock": 5},
    )
    assert dup.status_code == 409

    # Mise à jour du stock
    updated = client.put(f"/api/logistique/equipements/{eq_id}", json={"quantiteStock": 15})
    assert updated.status_code == 200
    assert updated.json()["quantiteDisponible"] == 15

    # Suppression
    deleted = client.delete(f"/api/logistique/equipements/{eq_id}")
    assert deleted.status_code == 204


def test_emprunt_et_restitution_publie_rabbitmq():
    eq = client.post(
        "/api/logistique/equipements",
        json={"designation": "Micro HF", "categorie": "AUDIOVISUEL", "quantiteStock": 5},
    ).json()

    retour_prevu = (datetime.utcnow() + timedelta(days=2)).isoformat()

    # Stock insuffisant -> 409
    too_many = client.post(
        "/api/logistique/emprunts",
        json={
            "equipementId": eq["id"],
            "evenementId": 42,
            "demandeurId": 7,
            "quantite": 9,
            "dateRetourPrevue": retour_prevu,
        },
    )
    assert too_many.status_code == 409

    # Emprunt valide (quantité 3 -> stock dispo passe à 2)
    emprunt = client.post(
        "/api/logistique/emprunts",
        json={
            "equipementId": eq["id"],
            "evenementId": 42,
            "demandeurId": 7,
            "quantite": 3,
            "dateRetourPrevue": retour_prevu,
        },
    )
    assert emprunt.status_code == 201
    emp_id = emprunt.json()["id"]
    assert client.get(f"/api/logistique/equipements/{eq['id']}").json()["quantiteDisponible"] == 2

    # Restitution -> remet le stock à 5 et publie materiel.restitue
    with patch("app.services.rabbitmq_manager.publish_materiel_restitue") as mock_pub:
        restitue = client.put(
            f"/api/logistique/emprunts/{emp_id}/restituer",
            json={"etat": "BON_ETAT", "commentaire": "RAS"},
        )
        assert restitue.status_code == 200
        assert restitue.json()["statut"] == "RESTITUEE"
        mock_pub.assert_called_once()
        kwargs = mock_pub.call_args.kwargs
        assert kwargs["evenement_id"] == 42
        assert kwargs["equipement_id"] == eq["id"]
        assert kwargs["etat"] == "BON_ETAT"

    assert client.get(f"/api/logistique/equipements/{eq['id']}").json()["quantiteDisponible"] == 5

    # Double restitution -> 409 Conflict (idempotence)
    again = client.put(f"/api/logistique/emprunts/{emp_id}/restituer", json={"etat": "BON_ETAT"})
    assert again.status_code == 409


def test_rabbitmq_handlers_convention_evenement_annulation():
    db = SessionLocal()
    try:
        services.seed_initial_data(db)

        # 1. convention.validee (standInclus=True) -> réserve un stand idempotemment
        msg_conv = {
            "conventionId": 99,
            "sponsorId": 12,
            "nomEntreprise": "ESPRIT Tech",
            "standInclus": True,
            "evenementId": 77,
        }
        services.handle_convention_validee(db, msg_conv)
        services.handle_convention_validee(db, msg_conv)  # idempotent
        stands_evt = services.list_stands(db, evenement_id=77)
        assert len(stands_evt) == 1
        assert stands_evt[0].nom_entreprise == "ESPRIT Tech"
        assert stands_evt[0].statut == "RESERVE"

        # 2. evenement.cree avec materielsDemandes -> pré-réservation EN_ATTENTE
        services.handle_evenement_cree(
            db,
            {
                "evenementId": 77,
                "organisateurId": 3,
                "materielsDemandes": ["Micro"],
            },
        )
        emprunts_evt = services.list_emprunts(db, evenement_id=77)
        assert len(emprunts_evt) == 1
        assert emprunts_evt[0].statut == "EN_ATTENTE"

        # 3. evenement.annule -> annule les emprunts et libère le stand
        services.handle_evenement_annule(db, {"evenementId": 77})
        assert len(services.list_stands(db, evenement_id=77)) == 0
        assert services.list_emprunts(db, evenement_id=77)[0].statut == "ANNULEE"
    finally:
        db.close()
