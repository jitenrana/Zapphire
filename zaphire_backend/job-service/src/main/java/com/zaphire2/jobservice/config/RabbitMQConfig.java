package com.zaphire2.jobservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter
        .Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "zaphire.exchange";
    public static final String JOB_DELETED_QUEUE =
            "job.deleted.queue";
    public static final String JOB_DELETED_ROUTING_KEY =
            "job.deleted";
    public static final String JOB_CLOSED_QUEUE =
            "job.closed.queue";
    public static final String JOB_CLOSED_ROUTING_KEY =
            "job.closed";

    @Bean
    public TopicExchange jobExchange() {
        return new TopicExchange(EXCHANGE);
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
    public Binding jobDeletedBinding() {
        return BindingBuilder
                .bind(jobDeletedQueue())
                .to(jobExchange())
                .with(JOB_DELETED_ROUTING_KEY);
    }

    @Bean
    public Binding jobClosedBinding() {
        return BindingBuilder
                .bind(jobClosedQueue())
                .to(jobExchange())
                .with(JOB_CLOSED_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter
    jobMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate jobRabbitTemplate(
            ConnectionFactory connectionFactory) {
        RabbitTemplate template =
                new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jobMessageConverter());
        return template;
    }
}
