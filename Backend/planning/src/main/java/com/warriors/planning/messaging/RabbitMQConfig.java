package com.warriors.planning.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "evenements.topic";
    public static final String ROUTING_CONVENTION_VALIDEE = "convention.validee";
    public static final String QUEUE_CONVENTION_VALIDEE = "planning.convention.validee";

    @Bean
    public TopicExchange evenementsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue conventionValideeQueue() {
        return new Queue(QUEUE_CONVENTION_VALIDEE, true);
    }

    @Bean
    public Binding conventionValideeBinding(Queue conventionValideeQueue, TopicExchange evenementsExchange) {
        return BindingBuilder.bind(conventionValideeQueue)
                .to(evenementsExchange)
                .with(ROUTING_CONVENTION_VALIDEE);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
