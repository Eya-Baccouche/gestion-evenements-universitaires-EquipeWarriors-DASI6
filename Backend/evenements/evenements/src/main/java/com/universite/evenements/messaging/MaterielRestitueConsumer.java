package com.universite.evenements.messaging;

import com.universite.evenements.config.RabbitMQConfig;
import com.universite.evenements.entity.Evenement;
import com.universite.evenements.event.MaterielRestitueEvent;
import com.universite.evenements.repository.EvenementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class MaterielRestitueConsumer {

    private final EvenementRepository evenementRepository;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_MATERIEL_RESTITUE)
    @Transactional
    public void onMaterielRestitue(MaterielRestitueEvent event) {
        if (event == null || event.getEvenementId() == null) {
            log.warn("Message materiel.restitue ignoré : evenementId manquant");
            return;
        }

        evenementRepository.findById(event.getEvenementId()).ifPresentOrElse(
                evenement -> marquerMaterielRestitue(evenement, event.getEtat()),
                () -> log.warn("Événement introuvable pour materiel.restitue : {}", event.getEvenementId())
        );
    }

    private void marquerMaterielRestitue(Evenement evenement, String etat) {
        evenement.setMaterielRestitue(true);
        evenementRepository.save(evenement);
        log.info("Matériel restitué enregistré pour l'événement {} (état : {})", evenement.getId(), etat);
    }
}

