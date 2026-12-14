from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session

from app import services
from app.database import get_db
from app.models import StatutEmprunt
from app.schemas import DemandeEmpruntCreate, DemandeEmpruntResponse, RestitutionRequest

router = APIRouter(prefix="/api/logistique/emprunts", tags=["Emprunts & Restitutions"])


@router.get("", response_model=list[DemandeEmpruntResponse], summary="Lister toutes les demandes d'emprunt")
def lister_emprunts(
    evenement_id: int | None = Query(default=None, alias="evenementId"),
    statut: StatutEmprunt | None = Query(default=None),
    db: Session = Depends(get_db),
):
    return services.list_emprunts(
        db,
        evenement_id=evenement_id,
        statut=statut.value if statut else None,
    )


@router.get(
    "/evenement/{evenement_id}",
    response_model=list[DemandeEmpruntResponse],
    summary="Lister les emprunts d'un événement",
)
def lister_emprunts_evenement(evenement_id: int, db: Session = Depends(get_db)):
    return services.list_emprunts(db, evenement_id=evenement_id)


@router.get("/{emprunt_id}", response_model=DemandeEmpruntResponse, summary="Détail d'une demande d'emprunt")
def detail_emprunt(emprunt_id: int, db: Session = Depends(get_db)):
    return services.get_emprunt(db, emprunt_id)


@router.post(
    "",
    response_model=DemandeEmpruntResponse,
    status_code=status.HTTP_201_CREATED,
    summary="Emprunter du matériel pour un événement (contrôle de stock + validation événement)",
)
def creer_emprunt(payload: DemandeEmpruntCreate, db: Session = Depends(get_db)):
    return services.create_emprunt(db, payload)


@router.put(
    "/{emprunt_id}/approuver",
    response_model=DemandeEmpruntResponse,
    summary="Approuver une pré-réservation EN_ATTENTE",
)
def approuver_emprunt(emprunt_id: int, db: Session = Depends(get_db)):
    return services.approuver_emprunt(db, emprunt_id)


@router.put(
    "/{emprunt_id}/restituer",
    response_model=DemandeEmpruntResponse,
    summary="Restituer le matériel et publier l'événement RabbitMQ materiel.restitue",
)
def restituer_emprunt(
    emprunt_id: int,
    payload: RestitutionRequest = RestitutionRequest(),
    db: Session = Depends(get_db),
):
    return services.restituer_emprunt(db, emprunt_id, payload)


@router.put(
    "/{emprunt_id}/annuler",
    response_model=DemandeEmpruntResponse,
    summary="Annuler un emprunt et remettre le matériel en stock",
)
def annuler_emprunt(emprunt_id: int, db: Session = Depends(get_db)):
    return services.annuler_emprunt(db, emprunt_id)
