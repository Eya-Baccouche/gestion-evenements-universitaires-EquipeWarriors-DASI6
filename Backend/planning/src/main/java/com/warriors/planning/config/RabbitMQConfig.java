package com.warriors.planning.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Planning est UNIQUEMENT CONSOMMATEUR de "evenement.cree"
 * depuis l'exchange topic "evenements.topic" du microservice Événements.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE             = "evenements.topic";
    public static final String EVENEMENT_CREE_QUEUE = "planning.evenement.cree";
    public static final String EVENEMENT_CREE_KEY   = "evenement.cree";

    @Bean
    public TopicExchange evenementsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue evenementCreeQueue() {
        return new Queue(EVENEMENT_CREE_QUEUE, true);
    }

    @Bean
    public Binding evenementCreeBinding() {
        return BindingBuilder.bind(evenementCreeQueue()).to(evenementsExchange()).with(EVENEMENT_CREE_KEY);
    }

    /** Utilise le type du parametre @RabbitListener (evite ClassNotFoundException inter-services). */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        typeMapper.setTrustedPackages("*");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
