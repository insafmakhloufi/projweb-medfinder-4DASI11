package com.medfinder.pharmacy.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);
    public static final String PHARMACY_ROUTING_PATTERN = "pharmacy.#";

    @Value("${app.rabbitmq.exchange:medfinder.events}")
    private String exchangeName;

    @Value("${app.rabbitmq.queue:medfinder.pharmacy.events}")
    private String queueName;

    @Bean
    public TopicExchange medfinderEventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue pharmacyEventsQueue() {
        return new Queue(queueName, true);
    }

    @Bean
    public Binding pharmacyEventsBinding(Queue pharmacyEventsQueue, TopicExchange medfinderEventsExchange) {
        return BindingBuilder.bind(pharmacyEventsQueue)
                .to(medfinderEventsExchange)
                .with(PHARMACY_ROUTING_PATTERN);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            MessageConverter jackson2JsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jackson2JsonMessageConverter);
        return template;
    }

    @Bean
    public ApplicationRunner rabbitInitializer(AmqpAdmin amqpAdmin) {
        return args -> {
            try {
                amqpAdmin.initialize();
                log.info("RabbitMQ exchange '{}' and queue '{}' initialized", exchangeName, queueName);
            } catch (AmqpException ex) {
                log.warn("RabbitMQ initialization skipped (broker unreachable): {}", ex.getMessage());
            }
        };
    }
}
