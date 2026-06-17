package com.zaphire2.applicationservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "zaphire.exchange";
    public static final String STATUS_QUEUE = "application.status.queue";
    public static final String STATUS_ROUTING_KEY = "application.status";
    public static final String INTERVIEW_QUEUE =
            "interview.scheduled.queue";
    public static final String INTERVIEW_ROUTING_KEY =
            "interview.scheduled";
    public static final String USER_DELETED_QUEUE =
            "user.deleted.queue";
    public static final String USER_DELETED_ROUTING_KEY =
            "user.deleted";
    public static final String JOB_DELETED_QUEUE =
            "job.deleted.queue";
    public static final String JOB_DELETED_ROUTING_KEY =
            "job.deleted";
    public static final String JOB_CLOSED_QUEUE =
            "job.closed.queue";
    public static final String JOB_CLOSED_ROUTING_KEY =
            "job.closed";
    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue statusQueue() {
        return new Queue(STATUS_QUEUE, true);
    }

    @Bean
    public Queue interviewQueue() {
        return new Queue(INTERVIEW_QUEUE, true);
    }

    @Bean
    public Queue userDeletedQueue() {
        return new Queue(USER_DELETED_QUEUE, true);
    }

    @Bean
    public Queue jobDeletedQueue() {
        return new Queue(JOB_DELETED_QUEUE, true);
    }

    @Bean
    public Queue jobClosedQueue() {
        return new Queue(JOB_CLOSED_QUEUE, true);
    }

    @Bean
    public Binding statusBinding(Queue statusQueue, TopicExchange exchange) {
        return BindingBuilder.bind(statusQueue)
                .to(exchange)
                .with(STATUS_ROUTING_KEY);
    }

    @Bean
    public Binding interviewBinding(Queue interviewQueue,
                                    TopicExchange exchange) {
        return BindingBuilder.bind(interviewQueue)
                .to(exchange)
                .with(INTERVIEW_ROUTING_KEY);
    }

    @Bean
    public Binding userDeletedBinding(Queue userDeletedQueue,
                                      TopicExchange exchange) {
        return BindingBuilder.bind(userDeletedQueue)
                .to(exchange)
                .with(USER_DELETED_ROUTING_KEY);
    }

    @Bean
    public Binding jobDeletedBinding(Queue jobDeletedQueue,
                                     TopicExchange exchange) {
        return BindingBuilder.bind(jobDeletedQueue)
                .to(exchange)
                .with(JOB_DELETED_ROUTING_KEY);
    }

    @Bean
    public Binding jobClosedBinding(Queue jobClosedQueue,
                                    TopicExchange exchange) {
        return BindingBuilder.bind(jobClosedQueue)
                .to(exchange)
                .with(JOB_CLOSED_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
