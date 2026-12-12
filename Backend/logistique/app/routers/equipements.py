from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session

from app import services
from app.database import get_db
from app.models import CategorieEquipement
from app.schemas import EquipementCreate, EquipementResponse, EquipementUpdate

router = APIRouter(prefix="/api/logistique/equipements", tags=["Équipements"])


@router.get("", response_model=list[EquipementResponse], summary="Lister tous les équipements")
def lister_equipements(
    categorie: CategorieEquipement | None = Query(default=None, description="Filtrer par catégorie"),
    disponibles: bool = Query(default=False, description="Afficher uniquement les équipements disponibles en stock"),
    db: Session = Depends(get_db),
):
    return services.list_equipements(
        db,
        categorie=categorie.value if categorie else None,
        disponibles_uniquement=disponibles,
    )


@router.get("/disponibles", response_model=list[EquipementResponse], summary="Lister les équipements disponibles")
def lister_equipements_disponibles(db: Session = Depends(get_db)):
    return services.list_equipements(db, disponibles_uniquement=True)


@router.get("/{equipement_id}", response_model=EquipementResponse, summary="Récupérer un équipement par ID")
def detail_equipement(equipement_id: int, db: Session = Depends(get_db)):
    return services.get_equipement(db, equipement_id)


@router.post(
    "",
    response_model=EquipementResponse,
    status_code=status.HTTP_201_CREATED,
    summary="Ajouter un nouvel équipement au stock",
)
def creer_equipement(payload: EquipementCreate, db: Session = Depends(get_db)):
    return services.create_equipement(db, payload)


@router.put("/{equipement_id}", response_model=EquipementResponse, summary="Modifier un équipement ou son stock")
def modifier_equipement(equipement_id: int, payload: EquipementUpdate, db: Session = Depends(get_db)):
    return services.update_equipement(db, equipement_id, payload)


@router.delete("/{equipement_id}", status_code=status.HTTP_204_NO_CONTENT, summary="Supprimer un équipement")
def supprimer_equipement(equipement_id: int, db: Session = Depends(get_db)):
    services.delete_equipement(db, equipement_id)
