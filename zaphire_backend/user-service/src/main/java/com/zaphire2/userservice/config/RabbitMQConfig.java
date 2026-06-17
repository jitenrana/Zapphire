package com.zaphire2.userservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "zaphire.exchange";
    public static final String USER_DELETED_QUEUE =
            "user.deleted.queue";
    public static final String USER_DELETED_ROUTING_KEY =
            "user.deleted";
    public static final String USER_REGISTERED_QUEUE =
            "user.registered.queue";
    public static final String USER_REGISTERED_ROUTING_KEY =
            "user.registered";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue userDeletedQueue() {
        return new Queue(USER_DELETED_QUEUE, true);
    }

    @Bean
    public Queue userRegisteredQueue() {
        return new Queue(USER_REGISTERED_QUEUE, true);
    }

    @Bean
    public Binding userDeletedBinding(
            Queue userDeletedQueue, TopicExchange exchange) {
        return BindingBuilder.bind(userDeletedQueue)
                .to(exchange)
                .with(USER_DELETED_ROUTING_KEY);
    }

    @Bean
    public Binding userRegisteredBinding(
            Queue userRegisteredQueue, TopicExchange exchange) {
        return BindingBuilder.bind(userRegisteredQueue)
                .to(exchange)
                .with(USER_REGISTERED_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory) {
        RabbitTemplate template =
                new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
