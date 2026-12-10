package com.esprit.competitions.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "evenements";
    public static final String QUEUE_FIDELITE = "fidelite.queue";
    public static final String ROUTING_KEY_VICTOIRE = "competition.gagnee";

    @Bean
    public TopicExchange evenementsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue fideliteQueue() {
        return new Queue(QUEUE_FIDELITE, true);
    }

    @Bean
    public Binding victoireBinding(Queue fideliteQueue, TopicExchange evenementsExchange) {
        return BindingBuilder.bind(fideliteQueue)
                .to(evenementsExchange)
                .with(ROUTING_KEY_VICTOIRE);
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}