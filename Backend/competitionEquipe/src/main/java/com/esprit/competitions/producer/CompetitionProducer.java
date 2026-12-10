package com.esprit.competitions.producer;

import com.esprit.competitions.config.RabbitMQConfig;
import com.esprit.competitions.dto.CompetitionTermineeEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class CompetitionProducer {

    private final RabbitTemplate rabbitTemplate;

    public CompetitionProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerCompetitionGagnee(CompetitionTermineeEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_VICTOIRE,
                event
        );
        System.out.println("Événement envoyé à RabbitMQ [" + RabbitMQConfig.ROUTING_KEY_VICTOIRE + "] : "
                + event.getTitre() + " | Gagnants : " + event.getParticipantIds());
    }
}