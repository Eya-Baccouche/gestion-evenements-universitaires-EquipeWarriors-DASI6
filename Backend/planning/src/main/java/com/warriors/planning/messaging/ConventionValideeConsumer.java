package com.warriors.planning.messaging;

import com.warriors.planning.entities.ReservationSalle;
import com.warriors.planning.entities.Salle;
import com.warriors.planning.entities.enums.RoleDemandeur;
import com.warriors.planning.entities.enums.StatutReservation;
import com.warriors.planning.entities.enums.StatutSalle;
import com.warriors.planning.repositories.ReservationSalleRepository;
import com.warriors.planning.repositories.SalleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConventionValideeConsumer {

    private final SalleRepository salleRepository;
    private final ReservationSalleRepository reservationRepository;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_CONVENTION_VALIDEE)
    @Transactional
    public void onConventionValidee(ConventionValideeMessage message) {
        log.info("ConventionValidee recue : conventionId={}, eventId={}, sponsorId={}, pack={}, standInclus={}",
                message.getConventionId(), message.getEvenementId(), message.getSponsorId(),
                message.getNomPack(), message.getStandInclus());

        if (!Boolean.TRUE.equals(message.getStandInclus())) {
            log.info("Aucun stand inclus pour le pack '{}', aucune reservation creee.", message.getNomPack());
            return;
        }

        List<Salle> sallesDisponibles = salleRepository.findByStatut(StatutSalle.DISPONIBLE);
        if (sallesDisponibles.isEmpty()) {
            log.warn("Aucune salle DISPONIBLE pour reserver le stand du sponsor {} (evenementId={}).",
                    message.getNomEntreprise(), message.getEvenementId());
            return;
        }

        Salle salle = sallesDisponibles.get(0);
        ReservationSalle reservation = ReservationSalle.builder()
                .salle(salle)
                .titre("Stand Sponsor - " + message.getNomEntreprise() + " (" + message.getNomPack() + ")")
                .description("Reservation automatique suite a la validation de la convention #"
                        + message.getConventionId() + " (sponsorId=" + message.getSponsorId() + ")")
                .dateReservation(LocalDate.now().plusDays(1))
                .heureDebut(LocalTime.of(8, 0))
                .heureFin(LocalTime.of(18, 0))
                .statut(StatutReservation.CONFIRMEE)
                .demandePar("Sponsor: " + message.getNomEntreprise())
                .roleDemandeur(RoleDemandeur.ORGANISATEUR)
                .evenementId(message.getEvenementId())
                .nombrePersonnes(2)
                .build();

        ReservationSalle saved = reservationRepository.save(reservation);
        log.info("Stand reserve automatiquement : reservationId={}, salle='{}', evenementId={}",
                saved.getId(), salle.getNom(), saved.getEvenementId());
    }
}
