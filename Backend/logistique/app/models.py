from datetime import datetime
from enum import Enum
from sqlalchemy import BigInteger, DateTime, ForeignKey, Integer, String, Text
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database import Base


class CategorieEquipement(str, Enum):
    AUDIOVISUEL = "AUDIOVISUEL"
    IOT_ROBOTIQUE = "IOT_ROBOTIQUE"
    INFORMATIQUE = "INFORMATIQUE"
    MOBILIER = "MOBILIER"
    RESEAU = "RESEAU"
    AUTRE = "AUTRE"


class StatutEmprunt(str, Enum):
    EN_ATTENTE = "EN_ATTENTE"
    APPROUVEE = "APPROUVEE"
    EMPRUNTEE = "EMPRUNTEE"
    RESTITUEE = "RESTITUEE"
    REFUSEE = "REFUSEE"
    ANNULEE = "ANNULEE"


class EtatRestitution(str, Enum):
    BON_ETAT = "BON_ETAT"
    ENDOMMAGE = "ENDOMMAGE"
    MANQUANT = "MANQUANT"


class StatutStand(str, Enum):
    DISPONIBLE = "DISPONIBLE"
    RESERVE = "RESERVE"
    OCCUPE = "OCCUPE"
    MAINTENANCE = "MAINTENANCE"


class Equipement(Base):
    __tablename__ = "equipements"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    designation: Mapped[str] = mapped_column(String(150), nullable=False, unique=True)
    categorie: Mapped[str] = mapped_column(String(50), nullable=False, default=CategorieEquipement.AUTRE.value)
    description: Mapped[str | None] = mapped_column(Text, nullable=True)
    quantite_stock: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    quantite_disponible: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    emprunts: Mapped[list["DemandeEmprunt"]] = relationship(
        "DemandeEmprunt", back_populates="equipement", cascade="all, delete-orphan"
    )


class DemandeEmprunt(Base):
    __tablename__ = "demandes_emprunt"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    equipement_id: Mapped[int] = mapped_column(Integer, ForeignKey("equipements.id", ondelete="CASCADE"), nullable=False)
    evenement_id: Mapped[int] = mapped_column(BigInteger, nullable=False, index=True)
    demandeur_id: Mapped[int] = mapped_column(BigInteger, nullable=False)
    quantite: Mapped[int] = mapped_column(Integer, nullable=False)
    date_emprunt: Mapped[datetime] = mapped_column(DateTime, nullable=False, default=datetime.utcnow)
    date_retour_prevue: Mapped[datetime] = mapped_column(DateTime, nullable=False)
    date_retour_effective: Mapped[datetime | None] = mapped_column(DateTime, nullable=True)
    etat_retour: Mapped[str | None] = mapped_column(String(30), nullable=True)
    commentaire: Mapped[str | None] = mapped_column(Text, nullable=True)
    statut: Mapped[str] = mapped_column(String(30), nullable=False, default=StatutEmprunt.APPROUVEE.value)

    equipement: Mapped["Equipement"] = relationship("Equipement", back_populates="emprunts")


class Stand(Base):
    __tablename__ = "stands"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    code: Mapped[str] = mapped_column(String(50), nullable=False, unique=True)
    zone: Mapped[str] = mapped_column(String(100), nullable=False)
    surface_m2: Mapped[int] = mapped_column(Integer, nullable=False, default=9)
    equipement_inclus: Mapped[str | None] = mapped_column(String(255), nullable=True)
    evenement_id: Mapped[int | None] = mapped_column(BigInteger, nullable=True, index=True)
    sponsor_id: Mapped[int | None] = mapped_column(BigInteger, nullable=True)
    convention_id: Mapped[int | None] = mapped_column(BigInteger, nullable=True, index=True)
    nom_entreprise: Mapped[str | None] = mapped_column(String(150), nullable=True)
    statut: Mapped[str] = mapped_column(String(30), nullable=False, default=StatutStand.DISPONIBLE.value)
