import logging
from datetime import datetime, timedelta
from fastapi import HTTPException, status
from sqlalchemy.orm import Session

from app.evenements_client import verifier_evenement_existe
from app.models import (
    CategorieEquipement,
    DemandeEmprunt,
    Equipement,
    EtatRestitution,
    Stand,
    StatutEmprunt,
    StatutStand,
)
from app.rabbitmq import rabbitmq_manager
from app.schemas import (
    DemandeEmpruntCreate,
    EquipementCreate,
    EquipementUpdate,
    RestitutionRequest,
    StandAffectationRequest,
    StandCreate,
)

logger = logging.getLogger("logistique.services")


# ==================== DONNÉES INITIALES (IDEMPOTENTES) ====================

def seed_initial_data(db: Session) -> None:
    if db.query(Equipement).count() == 0:
        equipements_demo = [
            Equipement(
                designation="Kit IoT ESP32",
                categorie=CategorieEquipement.IOT_ROBOTIQUE.value,
                description="Carte ESP32 Wi-Fi/BLE, capteurs température/ultrason, breadboard et câbles USB",
                quantite_stock=25,
                quantite_disponible=25,
            ),
            Equipement(
                designation="Micro sans fil Shure",
                categorie=CategorieEquipement.AUDIOVISUEL.value,
                description="Microphone dynamique UHF avec récepteur pour conférences et pitchs",
                quantite_stock=12,
                quantite_disponible=12,
            ),
            Equipement(
                designation="Vidéoprojecteur 4K",
                categorie=CategorieEquipement.AUDIOVISUEL.value,
                description="Projecteur HDMI haute luminosité pour amphithéâtres et salles",
                quantite_stock=8,
                quantite_disponible=8,
            ),
            Equipement(
                designation="Switch Ethernet 16 ports",
                categorie=CategorieEquipement.RESEAU.value,
                description="Switch Gigabit administrable pour hackathons et compétitions",
                quantite_stock=10,
                quantite_disponible=10,
            ),
            Equipement(
                designation="Multiprise parafoudre 6 prises",
                categorie=CategorieEquipement.MOBILIER.value,
                description="Rallonge 3m sécurisée pour tables d'équipes et stands sponsors",
                quantite_stock=40,
                quantite_disponible=40,
            ),
        ]
        db.add_all(equipements_demo)
        db.commit()
        logger.info("Catalogue initial de %d équipements inséré", len(equipements_demo))

    if db.query(Stand).count() == 0:
        stands_demo = [
            Stand(
                code="STAND-A1",
                zone="Hall Principal",
                surface_m2=12,
                equipement_inclus="Table 2m + 2 chaises + multiprise + écran TV",
                statut=StatutStand.DISPONIBLE.value,
            ),
            Stand(
                code="STAND-A2",
                zone="Hall Principal",
                surface_m2=12,
                equipement_inclus="Table 2m + 2 chaises + multiprise + écran TV",
                statut=StatutStand.DISPONIBLE.value,
            ),
            Stand(
                code="STAND-B1",
                zone="Esplanade Bloc G",
                surface_m2=9,
                equipement_inclus="Table + 2 chaises + prise électrique",
                statut=StatutStand.DISPONIBLE.value,
            ),
            Stand(
                code="STAND-B2",
                zone="Esplanade Bloc G",
                surface_m2=9,
                equipement_inclus="Table + 2 chaises + prise électrique",
                statut=StatutStand.DISPONIBLE.value,
            ),
        ]
        db.add_all(stands_demo)
        db.commit()
        logger.info("Catalogue initial de %d stands inséré", len(stands_demo))


# ==================== ÉQUIPEMENTS ====================

def list_equipements(db: Session, categorie: str | None = None, disponibles_uniquement: bool = False) -> list[Equipement]:
    query = db.query(Equipement)
    if categorie:
        query = query.filter(Equipement.categorie == categorie)
    if disponibles_uniquement:
        query = query.filter(Equipement.quantite_disponible > 0)
    return query.order_by(Equipement.id.asc()).all()


def get_equipement(db: Session, equipement_id: int) -> Equipement:
    equipement = db.get(Equipement, equipement_id)
    if not equipement:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Équipement introuvable (id={equipement_id})")
    return equipement


def create_equipement(db: Session, data: EquipementCreate) -> Equipement:
    existing = db.query(Equipement).filter(Equipement.designation.ilike(data.designation.strip())).first()
    if existing:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=f"Un équipement nommé '{data.designation}' existe déjà",
        )
    disponible = data.quantite_disponible if data.quantite_disponible is not None else data.quantite_stock
    if disponible > data.quantite_stock:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="La quantité disponible ne peut pas dépasser la quantité en stock",
        )
    equipement = Equipement(
        designation=data.designation.strip(),
        categorie=data.categorie.value,
        description=data.description,
        quantite_stock=data.quantite_stock,
        quantite_disponible=disponible,
    )
    db.add(equipement)
    db.commit()
    db.refresh(equipement)
    return equipement


def update_equipement(db: Session, equipement_id: int, data: EquipementUpdate) -> Equipement:
    equipement = get_equipement(db, equipement_id)
    if data.designation is not None:
        equipement.designation = data.designation.strip()
    if data.categorie is not None:
        equipement.categorie = data.categorie.value
    if data.description is not None:
        equipement.description = data.description
    if data.quantite_stock is not None:
        delta = data.quantite_stock - equipement.quantite_stock
        equipement.quantite_stock = data.quantite_stock
        if data.quantite_disponible is None:
            equipement.quantite_disponible = max(0, min(equipement.quantite_stock, equipement.quantite_disponible + delta))
    if data.quantite_disponible is not None:
        if data.quantite_disponible > equipement.quantite_stock:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="La quantité disponible ne peut pas dépasser la quantité en stock",
            )
        equipement.quantite_disponible = data.quantite_disponible
    db.commit()
    db.refresh(equipement)
    return equipement


def delete_equipement(db: Session, equipement_id: int) -> None:
    equipement = get_equipement(db, equipement_id)
    emprunts_actifs = (
        db.query(DemandeEmprunt)
        .filter(
            DemandeEmprunt.equipement_id == equipement_id,
            DemandeEmprunt.statut.in_([StatutEmprunt.APPROUVEE.value, StatutEmprunt.EMPRUNTEE.value]),
        )
        .count()
    )
    if emprunts_actifs > 0:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Impossible de supprimer un équipement ayant des emprunts en cours",
        )
    db.delete(equipement)
    db.commit()


# ==================== DEMANDES D'EMPRUNT ====================

def list_emprunts(db: Session, evenement_id: int | None = None, statut: str | None = None) -> list[DemandeEmprunt]:
    query = db.query(DemandeEmprunt)
    if evenement_id is not None:
        query = query.filter(DemandeEmprunt.evenement_id == evenement_id)
    if statut is not None:
        query = query.filter(DemandeEmprunt.statut == statut)
    return query.order_by(DemandeEmprunt.id.desc()).all()


def get_emprunt(db: Session, emprunt_id: int) -> DemandeEmprunt:
    emprunt = db.get(DemandeEmprunt, emprunt_id)
    if not emprunt:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Demande d'emprunt introuvable (id={emprunt_id})")
    return emprunt


def create_emprunt(db: Session, data: DemandeEmpruntCreate) -> DemandeEmprunt:
    verifier_evenement_existe(data.evenement_id)
    equipement = get_equipement(db, data.equipement_id)
    date_emprunt = data.date_emprunt or datetime.utcnow()
    if data.date_retour_prevue <= date_emprunt:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="La date de retour prévue doit être postérieure à la date d'emprunt",
        )
    if equipement.quantite_disponible < data.quantite:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=(
                f"Stock insuffisant pour '{equipement.designation}' : "
                f"demandé={data.quantite}, disponible={equipement.quantite_disponible}"
            ),
        )

    equipement.quantite_disponible -= data.quantite
    emprunt = DemandeEmprunt(
        equipement_id=equipement.id,
        evenement_id=data.evenement_id,
        demandeur_id=data.demandeur_id,
        quantite=data.quantite,
        date_emprunt=date_emprunt,
        date_retour_prevue=data.date_retour_prevue,
        commentaire=data.commentaire,
        statut=StatutEmprunt.EMPRUNTEE.value,
    )
    db.add(emprunt)
    db.commit()
    db.refresh(emprunt)
    return emprunt


def approuver_emprunt(db: Session, emprunt_id: int) -> DemandeEmprunt:
    emprunt = get_emprunt(db, emprunt_id)
    if emprunt.statut != StatutEmprunt.EN_ATTENTE.value:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=f"Seule une demande EN_ATTENTE peut être approuvée (statut actuel : {emprunt.statut})",
        )
    equipement = get_equipement(db, emprunt.equipement_id)
    if equipement.quantite_disponible < emprunt.quantite:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=f"Stock insuffisant pour approuver la demande (disponible={equipement.quantite_disponible})",
        )
    equipement.quantite_disponible -= emprunt.quantite
    emprunt.statut = StatutEmprunt.APPROUVEE.value
    db.commit()
    db.refresh(emprunt)
    return emprunt


def restituer_emprunt(db: Session, emprunt_id: int, data: RestitutionRequest) -> DemandeEmprunt:
    emprunt = get_emprunt(db, emprunt_id)
    if emprunt.statut == StatutEmprunt.RESTITUEE.value:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Ce matériel a déjà été restitué")
    if emprunt.statut in (StatutEmprunt.ANNULEE.value, StatutEmprunt.REFUSEE.value):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=f"Impossible de restituer une demande au statut {emprunt.statut}",
        )

    equipement = get_equipement(db, emprunt.equipement_id)
    if emprunt.statut in (StatutEmprunt.APPROUVEE.value, StatutEmprunt.EMPRUNTEE.value):
        if data.etat == EtatRestitution.BON_ETAT:
            equipement.quantite_disponible = min(equipement.quantite_stock, equipement.quantite_disponible + emprunt.quantite)
        elif data.etat == EtatRestitution.MANQUANT:
            equipement.quantite_stock = max(0, equipement.quantite_stock - emprunt.quantite)

    now = datetime.utcnow()
    emprunt.statut = StatutEmprunt.RESTITUEE.value
    emprunt.etat_retour = data.etat.value
    emprunt.date_retour_effective = now
    if data.commentaire:
        emprunt.commentaire = data.commentaire

    db.commit()
    db.refresh(emprunt)

    # Diffusion asynchrone RabbitMQ -> consommée par evenements-service et sponsors
    rabbitmq_manager.publish_materiel_restitue(
        evenement_id=emprunt.evenement_id,
        equipement_id=emprunt.equipement_id,
        etat=data.etat.value,
        date_restitution=now,
    )
    return emprunt


def annuler_emprunt(db: Session, emprunt_id: int) -> DemandeEmprunt:
    emprunt = get_emprunt(db, emprunt_id)
    if emprunt.statut in (StatutEmprunt.RESTITUEE.value, StatutEmprunt.ANNULEE.value):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=f"Impossible d'annuler une demande au statut {emprunt.statut}",
        )
    if emprunt.statut in (StatutEmprunt.APPROUVEE.value, StatutEmprunt.EMPRUNTEE.value):
        equipement = get_equipement(db, emprunt.equipement_id)
        equipement.quantite_disponible = min(equipement.quantite_stock, equipement.quantite_disponible + emprunt.quantite)
    emprunt.statut = StatutEmprunt.ANNULEE.value
    db.commit()
    db.refresh(emprunt)
    return emprunt


# ==================== STANDS ====================

def list_stands(db: Session, evenement_id: int | None = None, statut: str | None = None) -> list[Stand]:
    query = db.query(Stand)
    if evenement_id is not None:
        query = query.filter(Stand.evenement_id == evenement_id)
    if statut is not None:
        query = query.filter(Stand.statut == statut)
    return query.order_by(Stand.id.asc()).all()


def get_stand(db: Session, stand_id: int) -> Stand:
    stand = db.get(Stand, stand_id)
    if not stand:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Stand introuvable (id={stand_id})")
    return stand


def create_stand(db: Session, data: StandCreate) -> Stand:
    code = data.code.strip().upper()
    if db.query(Stand).filter(Stand.code == code).first():
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail=f"Le stand '{code}' existe déjà")
    stand = Stand(
        code=code,
        zone=data.zone.strip(),
        surface_m2=data.surface_m2,
        equipement_inclus=data.equipement_inclus,
        statut=StatutStand.DISPONIBLE.value,
    )
    db.add(stand)
    db.commit()
    db.refresh(stand)
    return stand


def affecter_stand(db: Session, stand_id: int, data: StandAffectationRequest) -> Stand:
    verifier_evenement_existe(data.evenement_id)
    stand = get_stand(db, stand_id)
    if stand.statut != StatutStand.DISPONIBLE.value:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=f"Le stand '{stand.code}' n'est pas disponible (statut : {stand.statut})",
        )
    stand.evenement_id = data.evenement_id
    stand.sponsor_id = data.sponsor_id
    stand.convention_id = data.convention_id
    stand.nom_entreprise = data.nom_entreprise
    stand.statut = StatutStand.RESERVE.value
    db.commit()
    db.refresh(stand)
    return stand


def liberer_stand(db: Session, stand_id: int) -> Stand:
    stand = get_stand(db, stand_id)
    stand.evenement_id = None
    stand.sponsor_id = None
    stand.convention_id = None
    stand.nom_entreprise = None
    stand.statut = StatutStand.DISPONIBLE.value
    db.commit()
    db.refresh(stand)
    return stand


def delete_stand(db: Session, stand_id: int) -> None:
    stand = get_stand(db, stand_id)
    if stand.statut in (StatutStand.RESERVE.value, StatutStand.OCCUPE.value):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Impossible de supprimer un stand actuellement réservé ou occupé",
        )
    db.delete(stand)
    db.commit()


# ==================== HANDLERS RABBITMQ (CONSOMMATEURS) ====================

def handle_convention_validee(db: Session, message: dict) -> None:
    """
    Consomme `convention.validee` (publié par sponsors) :
    si standInclus == True, réserve automatiquement un stand disponible pour le sponsor (idempotent par conventionId).
    """
    stand_inclus = message.get("standInclus")
    evenement_id = message.get("evenementId")
    convention_id = message.get("conventionId")
    sponsor_id = message.get("sponsorId")
    nom_entreprise = message.get("nomEntreprise") or f"Sponsor #{sponsor_id}"

    if not stand_inclus or not evenement_id:
        logger.info("convention.validee ignoré (standInclus=%s, evenementId=%s)", stand_inclus, evenement_id)
        return

    if convention_id is not None:
        already = db.query(Stand).filter(Stand.convention_id == convention_id).first()
        if already:
            logger.info("Stand %s déjà attribué à la convention %s (idempotent)", already.code, convention_id)
            return

    stand = db.query(Stand).filter(Stand.statut == StatutStand.DISPONIBLE.value).order_by(Stand.id.asc()).first()
    if stand is None:
        code = f"STAND-SP-{convention_id or int(datetime.utcnow().timestamp())}"
        stand = Stand(
            code=code,
            zone="Zone Sponsors (auto)",
            surface_m2=9,
            equipement_inclus="Table + 2 chaises + prise électrique",
            statut=StatutStand.DISPONIBLE.value,
        )
        db.add(stand)

    stand.evenement_id = evenement_id
    stand.sponsor_id = sponsor_id
    stand.convention_id = convention_id
    stand.nom_entreprise = nom_entreprise
    stand.statut = StatutStand.RESERVE.value
    db.commit()
    logger.info(
        "Stand %s réservé automatiquement pour sponsor '%s' (événement %s, convention %s)",
        stand.code,
        nom_entreprise,
        evenement_id,
        convention_id,
    )


def handle_evenement_cree(db: Session, message: dict) -> None:
    """
    Consomme `evenement.cree` (publié par evenements-service) :
    crée automatiquement des demandes d'emprunt EN_ATTENTE pour les `materielsDemandes` reconnus dans le catalogue.
    """
    evenement_id = message.get("evenementId")
    organisateur_id = message.get("organisateurId") or 1
    materiels = message.get("materielsDemandes") or []
    if not evenement_id or not materiels:
        return

    date_debut_raw = message.get("dateDebut")
    date_fin_raw = message.get("dateFin")
    try:
        date_emprunt = datetime.fromisoformat(date_debut_raw) if isinstance(date_debut_raw, str) else datetime.utcnow()
        date_retour = datetime.fromisoformat(date_fin_raw) if isinstance(date_fin_raw, str) else date_emprunt + timedelta(days=1)
    except ValueError:
        date_emprunt = datetime.utcnow()
        date_retour = date_emprunt + timedelta(days=1)

    for nom_materiel in materiels:
        if not isinstance(nom_materiel, str) or not nom_materiel.strip():
            continue
        equipement = db.query(Equipement).filter(Equipement.designation.ilike(f"%{nom_materiel.strip()}%")).first()
        if not equipement:
            continue
        deja_cree = (
            db.query(DemandeEmprunt)
            .filter(
                DemandeEmprunt.evenement_id == evenement_id,
                DemandeEmprunt.equipement_id == equipement.id,
            )
            .first()
        )
        if deja_cree:
            continue
        db.add(
            DemandeEmprunt(
                equipement_id=equipement.id,
                evenement_id=evenement_id,
                demandeur_id=organisateur_id,
                quantite=1,
                date_emprunt=date_emprunt,
                date_retour_prevue=date_retour,
                commentaire=f"Pré-réservation automatique suite à evenement.cree ({nom_materiel})",
                statut=StatutEmprunt.EN_ATTENTE.value,
            )
        )
    db.commit()
    logger.info("Pré-réservations matérielles traitées pour l'événement %s", evenement_id)


def handle_evenement_annule(db: Session, message: dict) -> None:
    """
    Consomme `evenement.annule` : libère tous les équipements empruntés et stands réservés pour cet événement.
    """
    evenement_id = message.get("evenementId")
    if not evenement_id:
        return

    emprunts = (
        db.query(DemandeEmprunt)
        .filter(
            DemandeEmprunt.evenement_id == evenement_id,
            DemandeEmprunt.statut.in_([StatutEmprunt.EN_ATTENTE.value, StatutEmprunt.APPROUVEE.value, StatutEmprunt.EMPRUNTEE.value]),
        )
        .all()
    )
    for emprunt in emprunts:
        if emprunt.statut in (StatutEmprunt.APPROUVEE.value, StatutEmprunt.EMPRUNTEE.value):
            eq = db.get(Equipement, emprunt.equipement_id)
            if eq:
                eq.quantite_disponible = min(eq.quantite_stock, eq.quantite_disponible + emprunt.quantite)
        emprunt.statut = StatutEmprunt.ANNULEE.value

    stands = db.query(Stand).filter(Stand.evenement_id == evenement_id).all()
    for stand in stands:
        stand.evenement_id = None
        stand.sponsor_id = None
        stand.convention_id = None
        stand.nom_entreprise = None
        stand.statut = StatutStand.DISPONIBLE.value

    db.commit()
    logger.info(
        "Ressources libérées suite à evenement.annule (événement %s : %d emprunts annulés, %d stands libérés)",
        evenement_id,
        len(emprunts),
        len(stands),
    )
