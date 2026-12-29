package com.universite.evenements.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "evenements.topic";
    public static final String EXCHANGE_PRESENCE = "evenements";
    public static final String ROUTING_KEY_PRESENCE_ENREGISTREE = "presence.enregistree";
    public static final String ROUTING_KEY_EVENEMENT_CREE = "evenement.cree";
    public static final String ROUTING_KEY_HACKATHON_CREE = "hackathon.cree";
    public static final String ROUTING_KEY_INSCRIPTION_VALIDEE = "inscription.validee";
    public static final String ROUTING_KEY_MATERIEL_RESTITUE = "materiel.restitue";
    public static final String QUEUE_MATERIEL_RESTITUE = "evenements.materiel.restitue.queue";

    @Bean
    public TopicExchange evenementsTopicExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    public Queue materielRestitueQueue() {
        return new Queue(QUEUE_MATERIEL_RESTITUE, true);
    }

    @Bean
    public Binding materielRestitueBinding(Queue materielRestitueQueue, TopicExchange evenementsTopicExchange) {
        return BindingBuilder
                .bind(materielRestitueQueue)
                .to(evenementsTopicExchange)
                .with(ROUTING_KEY_MATERIEL_RESTITUE);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }

    // Exchange écouté par le service Fidélité (présence aux événements)
    @Bean
    public TopicExchange presenceExchange() {
        return new TopicExchange(EXCHANGE_PRESENCE);
    }
}
