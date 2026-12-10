package com.warriors.planning.dto;

import com.warriors.planning.entities.*;

/** Conversions entite -> DTO (a appeler dans une transaction : les relations sont chargees paresseusement). */
public final class Mapper {

    private Mapper() {
    }

    public static BatimentDTO toDTO(Batiment b) {
        return new BatimentDTO(b.getId(), b.getNom(), b.getAdresse(), b.getNbEtages());
    }

    public static SalleDTO toDTO(Salle s) {
        return new SalleDTO(s.getId(), s.getNom(), s.getTypeSalle(), s.getCapacite(), s.getEtage(),
                s.getBatiment().getId(), s.getBatiment().getNom(), s.getEquipements(), s.getStatut(),
                s.getDescription());
    }

    public static TableSalleDTO toDTO(TableSalle t) {
        return new TableSalleDTO(t.getId(), t.getNumero(), t.getCapacite(), t.getSalle().getId(),
                t.getSalle().getNom(), t.getStatut(), t.getDescription());
    }

    public static ReservationDTO toDTO(ReservationSalle r) {
        TableSalle t = r.getTableSalle();
        return new ReservationDTO(r.getId(), r.getSalle().getId(), r.getSalle().getNom(),
                r.getSalle().getBatiment().getNom(),
                t == null ? null : t.getId(), t == null ? null : t.getNumero(),
                r.getTitre(), r.getDescription(), r.getDateReservation(), r.getHeureDebut(), r.getHeureFin(),
                r.getStatut(), r.getDemandePar(), r.getRoleDemandeur(), r.getEvenementId(),
                r.getNombrePersonnes(), r.getMotifRefus(), r.getDateCreation(), r.getDateModification());
    }
}
