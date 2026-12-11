from datetime import datetime
from pydantic import BaseModel, ConfigDict, Field

from app.models import CategorieEquipement, EtatRestitution, StatutEmprunt, StatutStand


def to_camel(field_name: str) -> str:
    parts = field_name.split("_")
    return parts[0] + "".join(word.capitalize() for word in parts[1:])


class CamelModel(BaseModel):
    model_config = ConfigDict(
        from_attributes=True,
        alias_generator=to_camel,
        populate_by_name=True,
    )


# ==================== ÉQUIPEMENTS ====================

class EquipementCreate(CamelModel):
    designation: str = Field(..., min_length=2, max_length=150, examples=["Kit IoT ESP32"])
    categorie: CategorieEquipement = Field(default=CategorieEquipement.AUTRE)
    description: str | None = Field(default=None, examples=["Carte ESP32 + capteurs + câbles USB"])
    quantite_stock: int = Field(..., ge=0, examples=[20])
    quantite_disponible: int | None = Field(default=None, ge=0)


class EquipementUpdate(CamelModel):
    designation: str | None = Field(default=None, min_length=2, max_length=150)
    categorie: CategorieEquipement | None = None
    description: str | None = None
    quantite_stock: int | None = Field(default=None, ge=0)
    quantite_disponible: int | None = Field(default=None, ge=0)


class EquipementResponse(CamelModel):
    id: int
    designation: str
    categorie: str
    description: str | None = None
    quantite_stock: int
    quantite_disponible: int


# ==================== DEMANDES D'EMPRUNT ====================

class DemandeEmpruntCreate(CamelModel):
    equipement_id: int = Field(..., gt=0, examples=[1])
    evenement_id: int = Field(..., gt=0, examples=[1])
    demandeur_id: int = Field(..., gt=0, examples=[10])
    quantite: int = Field(..., gt=0, examples=[3])
    date_emprunt: datetime | None = None
    date_retour_prevue: datetime = Field(..., examples=["2026-12-25T18:00:00"])
    commentaire: str | None = None


class RestitutionRequest(CamelModel):
    etat: EtatRestitution = Field(default=EtatRestitution.BON_ETAT)
    commentaire: str | None = Field(default=None, examples=["Matériel vérifié et complet"])


class DemandeEmpruntResponse(CamelModel):
    id: int
    equipement_id: int
    evenement_id: int
    demandeur_id: int
    quantite: int
    date_emprunt: datetime
    date_retour_prevue: datetime
    date_retour_effective: datetime | None = None
    etat_retour: str | None = None
    commentaire: str | None = None
    statut: StatutEmprunt


# ==================== STANDS ====================

class StandCreate(CamelModel):
    code: str = Field(..., min_length=2, max_length=50, examples=["STAND-B1"])
    zone: str = Field(..., min_length=2, max_length=100, examples=["Hall Principal"])
    surface_m2: int = Field(default=9, ge=2, le=200)
    equipement_inclus: str | None = Field(default="Table + 2 chaises + prise électrique")


class StandAffectationRequest(CamelModel):
    evenement_id: int = Field(..., gt=0, examples=[1])
    sponsor_id: int | None = Field(default=None, gt=0, examples=[1])
    convention_id: int | None = Field(default=None, gt=0)
    nom_entreprise: str | None = Field(default=None, max_length=150, examples=["TechCorp Tunisia"])


class StandResponse(CamelModel):
    id: int
    code: str
    zone: str
    surface_m2: int
    equipement_inclus: str | None = None
    evenement_id: int | None = None
    sponsor_id: int | None = None
    convention_id: int | None = None
    nom_entreprise: str | None = None
    statut: StatutStand
