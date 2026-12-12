package com.esprit.competitions.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // --- Producer vers Fidélité ---
    public static final String EXCHANGE = "evenements";
    public static final String QUEUE_FIDELITE = "fidelite.queue";
    public static final String ROUTING_KEY_VICTOIRE = "competition.gagnee";

    // --- Consumer depuis Événements (création d'un Hackathon) ---
    public static final String EXCHANGE_EVENEMENTS_TOPIC = "evenements.topic";
    public static final String QUEUE_HACKATHON_CREE = "competitions.hackathon.cree.queue";
    public static final String ROUTING_KEY_HACKATHON_CREE = "hackathon.cree";

    @Bean("evenementsExchange")
    public TopicExchange evenementsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean("fideliteQueue")
    public Queue fideliteQueue() {
        return new Queue(QUEUE_FIDELITE, true);
    }

    @Bean
    public Binding victoireBinding(
            @Qualifier("fideliteQueue") Queue fideliteQueue,
            @Qualifier("evenementsExchange") TopicExchange evenementsExchange) {
        return BindingBuilder.bind(fideliteQueue)
                .to(evenementsExchange)
                .with(ROUTING_KEY_VICTOIRE);
    }

    @Bean("evenementsTopicExchange")
    public TopicExchange evenementsTopicExchange() {
        return new TopicExchange(EXCHANGE_EVENEMENTS_TOPIC, true, false);
    }

    @Bean("hackathonCreeQueue")
    public Queue hackathonCreeQueue() {
        return new Queue(QUEUE_HACKATHON_CREE, true);
    }

    @Bean
    public Binding hackathonCreeBinding(
            @Qualifier("hackathonCreeQueue") Queue hackathonCreeQueue,
            @Qualifier("evenementsTopicExchange") TopicExchange evenementsTopicExchange) {
        return BindingBuilder.bind(hackathonCreeQueue)
                .to(evenementsTopicExchange)
                .with(ROUTING_KEY_HACKATHON_CREE);
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        // Utilise le type du paramètre @RabbitListener (évite ClassNotFoundException entre packages de microservices)
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        typeMapper.setTrustedPackages("*");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}