package com.medfinder.reservation.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MS4 publie reservation.*, alert.triggered et stock.released ;
 * il consomme stock.replenished (MS3) et pharmacy.# (MS1).
 */
@Configuration
public class RabbitMQConfig {

    public static final String PHARMACY_ROUTING_PATTERN = "pharmacy.#";
    public static final String EXCHANGE = "medfinder.events";
    public static final String ALERT_TRIGGERED = "alert.triggered";
    public static final String STOCK_RELEASED = "stock.released";
    public static final String STOCK_REPLENISHED = "stock.replenished";
    public static final String REPLENISHED_QUEUE = "reservation-service.stock-replenished";
    public static final String REPLENISHED_DLQ = REPLENISHED_QUEUE + ".dlq";

    @Value("${app.rabbitmq.pharmacy-queue:medfinder.reservation.pharmacy.events}")
    private String pharmacyQueueName;

    @Bean
    public TopicExchange medfinderEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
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
    public Queue stockReplenishedQueue() {
        return QueueBuilder.durable(REPLENISHED_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(REPLENISHED_DLQ)
                .build();
    }

    /** Messages en échec après 3 essais, gardés pour analyse. */
    @Bean
    public Queue stockReplenishedDlq() {
        return new Queue(REPLENISHED_DLQ, true);
    }

    @Bean
    public Binding stockReplenishedBinding() {
        return BindingBuilder.bind(stockReplenishedQueue()).to(medfinderEventsExchange()).with(STOCK_REPLENISHED);
    }

    /** ObjectMapper de Spring Boot : dates ISO 8601 et clés inconnues ignorées. */
    @Bean
    public MessageConverter jackson2JsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
