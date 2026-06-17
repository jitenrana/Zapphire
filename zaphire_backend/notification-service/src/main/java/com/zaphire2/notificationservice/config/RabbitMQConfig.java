package com.zaphire2.notificationservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "zaphire.exchange";
    public static final String STATUS_QUEUE =
            "application.status.queue";
    public static final String STATUS_ROUTING_KEY =
            "application.status";
    public static final String USER_REGISTERED_QUEUE =
            "user.registered.queue";
    public static final String USER_REGISTERED_ROUTING_KEY =
            "user.registered";
    public static final String INTERVIEW_QUEUE =
            "interview.scheduled.queue";
    public static final String INTERVIEW_ROUTING_KEY =
            "interview.scheduled";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue statusQueue() {
        return new Queue(STATUS_QUEUE, true);
    }

    @Bean
    public Queue userRegisteredQueue() {
        return new Queue(USER_REGISTERED_QUEUE, true);
    }

    @Bean
    public Queue interviewQueue() {
        return new Queue(INTERVIEW_QUEUE, true);
    }

    @Bean
    public Binding statusBinding(Queue statusQueue,
                                 TopicExchange exchange) {
        return BindingBuilder.bind(statusQueue)
                .to(exchange)
                .with(STATUS_ROUTING_KEY);
    }

    @Bean
    public Binding userRegisteredBinding(Queue userRegisteredQueue,
                                         TopicExchange exchange) {
        return BindingBuilder.bind(userRegisteredQueue)
                .to(exchange)
                .with(USER_REGISTERED_ROUTING_KEY);
    }

    @Bean
    public Binding interviewBinding(Queue interviewQueue,
                                    TopicExchange exchange) {
        return BindingBuilder.bind(interviewQueue)
                .to(exchange)
                .with(INTERVIEW_ROUTING_KEY);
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
