package com.warriors.planning.consumer;

import com.warriors.planning.config.RabbitMQConfig;
import com.warriors.planning.dto.EvenementCreeMessage;
import com.warriors.planning.exceptions.BusinessException;
import com.warriors.planning.exceptions.ResourceNotFoundException;
import com.warriors.planning.services.VerrouEvenementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

/** Ecoute la queue liee a "evenement.cree" et declenche le verrouillage de la salle. */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvenementConsumer {

    private final VerrouEvenementService verrouService;

    @RabbitListener(queues = RabbitMQConfig.EVENEMENT_CREE_QUEUE)
    public void recevoirEvenementCree(EvenementCreeMessage message) {
        System.out.println("===========================");
        System.out.println("    NOUVELLE NOTIFICATION   ");
        System.out.println("===========================");
        System.out.println("evenement.cree reçu : " + message);
        System.out.println("===========================");
        try {
            verrouService.verrouiller(message);
        } catch (BusinessException | ResourceNotFoundException e) {
            // Erreur metier (salle fermee, creneau deja pris, capacite...) : on journalise, on ne rejoue pas.
            log.warn("Verrou impossible pour l'événement {} : {}", message.evenementId(), e.getMessage());
        }
    }
}
