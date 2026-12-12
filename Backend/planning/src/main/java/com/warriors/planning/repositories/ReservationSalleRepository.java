package com.warriors.planning.repositories;

import com.warriors.planning.entities.ReservationSalle;
import com.warriors.planning.entities.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface ReservationSalleRepository extends JpaRepository<ReservationSalle, Long> {

    String DETAILS = "SELECT r FROM ReservationSalle r JOIN FETCH r.salle s JOIN FETCH s.batiment LEFT JOIN FETCH r.tableSalle ";

    /** Toutes les reservations, les plus recentes d'abord (R-A5). */
    @Query(DETAILS + "ORDER BY r.dateReservation DESC, r.heureDebut DESC")
    List<ReservationSalle> findAllDetails();

    /** R-O4 : reservations d'un demandeur. */
    @Query(DETAILS + "WHERE r.demandePar = :demandePar ORDER BY r.dateReservation DESC, r.heureDebut DESC")
    List<ReservationSalle> findByDemandePar(@Param("demandePar") String demandePar);

    /** R-O6 : planning d'une salle sur une periode (reservations actives). */
    @Query(DETAILS + """
           WHERE s.id = :salleId
             AND r.statut IN :statuts
             AND r.dateReservation BETWEEN :dateDebut AND :dateFin
           ORDER BY r.dateReservation, r.heureDebut
           """)
    List<ReservationSalle> findPlanningSalle(@Param("salleId") Long salleId,
                                             @Param("dateDebut") LocalDate dateDebut,
                                             @Param("dateFin") LocalDate dateFin,
                                             @Param("statuts") Collection<StatutReservation> statuts);

    /**
     * R-S1, reservation de toute la salle : conflit avec n'importe quelle reservation active
     * de la salle (salle entiere ou table) qui chevauche [debut, fin[.
     */
    @Query("""
           SELECT COUNT(r) FROM ReservationSalle r
           WHERE r.salle.id = :salleId
             AND r.statut IN :statuts
             AND r.dateReservation = :date
             AND r.heureDebut < :fin
             AND r.heureFin > :debut
             AND r.id <> :excludeId
           """)
    long compterConflitsSalle(@Param("salleId") Long salleId,
                              @Param("date") LocalDate date,
                              @Param("debut") LocalTime debut,
                              @Param("fin") LocalTime fin,
                              @Param("statuts") Collection<StatutReservation> statuts,
                              @Param("excludeId") Long excludeId);

    /**
     * R-S1, reservation d'une table : conflit avec la meme table ou avec une reservation
     * de la salle entiere sur le meme creneau.
     */
    @Query("""
           SELECT COUNT(r) FROM ReservationSalle r
           WHERE r.salle.id = :salleId
             AND (r.tableSalle IS NULL OR r.tableSalle.id = :tableId)
             AND r.statut IN :statuts
             AND r.dateReservation = :date
             AND r.heureDebut < :fin
             AND r.heureFin > :debut
             AND r.id <> :excludeId
           """)
    long compterConflitsTable(@Param("salleId") Long salleId,
                              @Param("tableId") Long tableId,
                              @Param("date") LocalDate date,
                              @Param("debut") LocalTime debut,
                              @Param("fin") LocalTime fin,
                              @Param("statuts") Collection<StatutReservation> statuts,
                              @Param("excludeId") Long excludeId);

    boolean existsBySalleId(Long salleId);

    boolean existsBySalleIdAndStatutIn(Long salleId, Collection<StatutReservation> statuts);

    boolean existsByTableSalleIdAndStatutIn(Long tableId, Collection<StatutReservation> statuts);

    /** Idempotence du verrou evenement.cree : l'evenement a-t-il deja une reservation active ? */
    boolean existsByEvenementIdAndStatutIn(Long evenementId, Collection<StatutReservation> statuts);
}
