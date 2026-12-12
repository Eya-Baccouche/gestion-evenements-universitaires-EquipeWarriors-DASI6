package com.universite.evenements.messaging;

import com.universite.evenements.config.RabbitMQConfig;
import com.universite.evenements.entity.DetailEvenement;
import com.universite.evenements.entity.Evenement;
import com.universite.evenements.entity.Inscription;
import com.universite.evenements.event.EvenementCreeEvent;
import com.universite.evenements.event.HackathonCreeEvent;
import com.universite.evenements.event.InscriptionValideeEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Collections;

@Service
@RequiredArgsConstructor
@Slf4j
public class EvenementEventProducer {

    private final RabbitTemplate rabbitTemplate;

    public void publierEvenementCree(Evenement evenement) {
        DetailEvenement detail = evenement.getDetail();
        EvenementCreeEvent payload = EvenementCreeEvent.builder()
                .evenementId(evenement.getId())
                .titre(evenement.getTitre())
                .type(evenement.getType())
                .dateDebut(evenement.getDateDebut())
                .dateFin(evenement.getDateFin())
                .salleId(evenement.getSalleId())
                .organisateurId(evenement.getOrganisateurId())
                .capacite(evenement.getCapacite())
                .nombrePersonnes(evenement.getCapacite())
                .nbTables(detail != null ? detail.getNbTables() : null)
                .nbStands(detail != null ? detail.getNbStands() : null)
                .materielsDemandes(detail != null && detail.getMaterielsDemandes() != null
                        ? new ArrayList<>(detail.getMaterielsDemandes())
                        : Collections.emptyList())
                .build();

        envoyer(RabbitMQConfig.ROUTING_KEY_EVENEMENT_CREE, payload);
    }

    public void publierHackathonCree(Evenement evenement) {
        DetailEvenement detail = evenement.getDetail();
        HackathonCreeEvent payload = HackathonCreeEvent.builder()
                .evenementId(evenement.getId())
                .titre(evenement.getTitre())
                .description(evenement.getDescription())
                .dateDebut(evenement.getDateDebut())
                .dateFin(evenement.getDateFin())
                .capacite(evenement.getCapacite())
                .nbTables(detail != null ? detail.getNbTables() : null)
                .organisateurId(evenement.getOrganisateurId())
                .build();

        envoyer(RabbitMQConfig.ROUTING_KEY_HACKATHON_CREE, payload);
    }

    public void publierInscriptionValidee(Inscription inscription) {
        InscriptionValideeEvent payload = InscriptionValideeEvent.builder()
                .inscriptionId(inscription.getId())
                .evenementId(inscription.getEvenement() != null ? inscription.getEvenement().getId() : null)
                .participantId(inscription.getParticipantId())
                .date(inscription.getDate())
                .build();

        envoyer(RabbitMQConfig.ROUTING_KEY_INSCRIPTION_VALIDEE, payload);
    }

    private void envoyer(String routingKey, Object payload) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    doSend(routingKey, payload);
                }
            });
            return;
        }
        doSend(routingKey, payload);
    }

    private void doSend(String routingKey, Object payload) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, routingKey, payload);
            log.info("Événement RabbitMQ publié sur {} [{}]", RabbitMQConfig.EXCHANGE_NAME, routingKey);
        } catch (Exception ex) {
            log.error("Échec publication RabbitMQ sur {} [{}] : {}",
                    RabbitMQConfig.EXCHANGE_NAME, routingKey, ex.getMessage(), ex);
        }
    }
}
