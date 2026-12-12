package com.warriors.planning.repositories;

import com.warriors.planning.entities.Salle;
import com.warriors.planning.entities.StatutReservation;
import com.warriors.planning.entities.StatutSalle;
import com.warriors.planning.entities.TypeSalle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface SalleRepository extends JpaRepository<Salle, Long> {

    List<Salle> findByBatimentId(Long batimentId);

    List<Salle> findByStatut(StatutSalle statut);

    List<Salle> findByTypeSalleAndStatut(TypeSalle typeSalle, StatutSalle statut);

    boolean existsByNomIgnoreCaseAndBatimentId(String nom, Long batimentId);

    boolean existsByNomIgnoreCaseAndBatimentIdAndIdNot(String nom, Long batimentId, Long id);

    boolean existsByBatimentId(Long batimentId);

    @Query("SELECT s FROM Salle s JOIN FETCH s.batiment")
    List<Salle> findAllAvecBatiment();

    /**
     * R-O5 : salles DISPONIBLES sans aucune reservation active (EN_ATTENTE ou CONFIRMEE)
     * qui chevauche le creneau [debut, fin[ a la date donnee.
     * Les filtres type / capacite / batiment / equipement sont appliques dans le service.
     */
    @Query("""
           SELECT s FROM Salle s JOIN FETCH s.batiment
           WHERE s.statut = com.warriors.planning.entities.StatutSalle.DISPONIBLE
             AND NOT EXISTS (
                 SELECT 1 FROM ReservationSalle r
                 WHERE r.salle = s
                   AND r.statut IN :statuts
                   AND r.dateReservation = :date
                   AND r.heureDebut < :fin
                   AND r.heureFin > :debut)
           """)
    List<Salle> findSallesDisponibles(@Param("date") LocalDate date,
                                      @Param("debut") LocalTime debut,
                                      @Param("fin") LocalTime fin,
                                      @Param("statuts") Collection<StatutReservation> statuts);
}
