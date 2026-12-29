package com.medfinder.reservation.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String PHARMACY_ROUTING_PATTERN = "pharmacy.#";

    @Value("${app.rabbitmq.exchange:medfinder.events}")
    private String exchangeName;

    @Value("${app.rabbitmq.pharmacy-queue:medfinder.reservation.pharmacy.events}")
    private String pharmacyQueueName;

    @Bean
    public TopicExchange medfinderEventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue reservationPharmacyEventsQueue() {
        return new Queue(pharmacyQueueName, true);
    }

    @Bean
    public Binding reservationPharmacyEventsBinding(
            Queue reservationPharmacyEventsQueue,
            TopicExchange medfinderEventsExchange) {
        return BindingBuilder.bind(reservationPharmacyEventsQueue)
                .to(medfinderEventsExchange)
                .with(PHARMACY_ROUTING_PATTERN);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
