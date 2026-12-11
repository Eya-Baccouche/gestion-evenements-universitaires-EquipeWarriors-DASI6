package com.esprit.competitions.consumer;

import com.esprit.competitions.config.RabbitMQConfig;
import com.esprit.competitions.dto.HackathonCreeEvent;
import com.esprit.competitions.entity.Competition;
import com.esprit.competitions.entity.StatutCompetition;
import com.esprit.competitions.repository.CompetitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class HackathonConsumer {

    private final CompetitionRepository competitionRepository;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_HACKATHON_CREE)
    @Transactional
    public void onHackathonCree(HackathonCreeEvent event) {
        if (event == null || event.getEvenementId() == null) {
            log.warn("Message hackathon.cree reçu sans evenementId, ignoré.");
            return;
        }

        // Garde d'idempotence : éviter de créer une compétition en double pour le même événement
        if (competitionRepository.existsByEvenementId(event.getEvenementId())) {
            log.info("Une compétition existe déjà pour l'événement ID {}. Message hackathon.cree ignoré.",
                    event.getEvenementId());
            return;
        }

        LocalDateTime dateDebut = event.getDateDebut() != null ? event.getDateDebut() : LocalDateTime.now();
        LocalDateTime dateFin = event.getDateFin() != null ? event.getDateFin() : dateDebut.plusDays(1);

        int nbEquipesMax = 20;
        if (event.getNbTables() != null && event.getNbTables() > 0) {
            nbEquipesMax = event.getNbTables();
        } else if (event.getCapacite() != null && event.getCapacite() > 0) {
            nbEquipesMax = Math.max(1, event.getCapacite() / 4);
        }

        Competition competition = Competition.builder()
                .titre(event.getTitre() != null ? event.getTitre() : "Hackathon #" + event.getEvenementId())
                .description(event.getDescription())
                .dateDebut(dateDebut)
                .dateFin(dateFin)
                .tailleEquipeMin(2)
                .tailleEquipeMax(5)
                .nbEquipesMax(nbEquipesMax)
                .statut(StatutCompetition.PLANIFIEE)
                .evenementId(event.getEvenementId())
                .build();

        Competition saved = competitionRepository.save(competition);
        log.info("Compétition '{}' (ID: {}) créée automatiquement suite à l'événement RabbitMQ [hackathon.cree] (evenementId={})",
                saved.getTitre(), saved.getId(), saved.getEvenementId());
    }
}
