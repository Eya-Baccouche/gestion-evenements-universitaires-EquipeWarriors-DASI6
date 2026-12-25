package com.warriors.planning.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Planning est CONSOMMATEUR de :
 * - "evenement.cree"    → crée et confirme automatiquement une réservation
 * - "evenement.annule"  → annule automatiquement la réservation liée
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE                   = "evenements.topic";

    public static final String EVENEMENT_CREE_QUEUE       = "planning.evenement.cree";
    public static final String EVENEMENT_CREE_KEY         = "evenement.cree";

    public static final String EVENEMENT_ANNULE_QUEUE     = "planning.evenement.annule";
    public static final String EVENEMENT_ANNULE_KEY       = "evenement.annule";

    // Clés de publication vers Événements
    public static final String SALLE_CONFIRMEE_KEY        = "planning.salle.confirmee";
    public static final String SALLE_REFUSEE_KEY          = "planning.salle.refusee";

    @Bean
    public TopicExchange evenementsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // --- Queue evenement.cree
    @Bean
    public Queue evenementCreeQueue() {
        return new Queue(EVENEMENT_CREE_QUEUE, true);
    }

    @Bean
    public Binding evenementCreeBinding() {
        return BindingBuilder.bind(evenementCreeQueue()).to(evenementsExchange()).with(EVENEMENT_CREE_KEY);
    }

    // --- Queue evenement.annule
    @Bean
    public Queue evenementAnnuleQueue() {
        return new Queue(EVENEMENT_ANNULE_QUEUE, true);
    }

    @Bean
    public Binding evenementAnnuleBinding() {
        return BindingBuilder.bind(evenementAnnuleQueue()).to(evenementsExchange()).with(EVENEMENT_ANNULE_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
