from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session

from app import services
from app.database import get_db
from app.models import StatutStand
from app.schemas import StandAffectationRequest, StandCreate, StandResponse

router = APIRouter(prefix="/api/logistique/stands", tags=["Stands & Zones"])


@router.get("", response_model=list[StandResponse], summary="Lister tous les stands")
def lister_stands(
    evenement_id: int | None = Query(default=None, alias="evenementId"),
    statut: StatutStand | None = Query(default=None),
    db: Session = Depends(get_db),
):
    return services.list_stands(
        db,
        evenement_id=evenement_id,
        statut=statut.value if statut else None,
    )


@router.get("/evenement/{evenement_id}", response_model=list[StandResponse], summary="Lister les stands d'un événement")
def lister_stands_evenement(evenement_id: int, db: Session = Depends(get_db)):
    return services.list_stands(db, evenement_id=evenement_id)


@router.get("/{stand_id}", response_model=StandResponse, summary="Détail d'un stand")
def detail_stand(stand_id: int, db: Session = Depends(get_db)):
    return services.get_stand(db, stand_id)


@router.post(
    "",
    response_model=StandResponse,
    status_code=status.HTTP_201_CREATED,
    summary="Créer un nouveau stand",
)
def creer_stand(payload: StandCreate, db: Session = Depends(get_db)):
    return services.create_stand(db, payload)


@router.put(
    "/{stand_id}/affecter",
    response_model=StandResponse,
    summary="Affecter un stand disponible à un événement / sponsor",
)
def affecter_stand(stand_id: int, payload: StandAffectationRequest, db: Session = Depends(get_db)):
    return services.affecter_stand(db, stand_id, payload)


@router.put("/{stand_id}/liberer", response_model=StandResponse, summary="Libérer un stand")
def liberer_stand(stand_id: int, db: Session = Depends(get_db)):
    return services.liberer_stand(db, stand_id)


@router.delete("/{stand_id}", status_code=status.HTTP_204_NO_CONTENT, summary="Supprimer un stand")
def supprimer_stand(stand_id: int, db: Session = Depends(get_db)):
    services.delete_stand(db, stand_id)
