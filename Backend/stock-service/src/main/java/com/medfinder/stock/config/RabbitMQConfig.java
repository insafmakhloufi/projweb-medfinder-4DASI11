package com.medfinder.stock.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MS3 publie stock.replenished et consomme stock.released.
 * Le consommateur déclare sa queue : MS4 et MS5 déclarent les leurs, liées au même exchange.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "medfinder.events";
    public static final String STOCK_REPLENISHED = "stock.replenished";
    public static final String STOCK_RELEASED = "stock.released";
    public static final String RELEASED_QUEUE = "stock-service.stock-released";
    public static final String RELEASED_DLQ = RELEASED_QUEUE + ".dlq";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue releasedQueue() {
        return QueueBuilder.durable(RELEASED_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(RELEASED_DLQ)
                .build();
    }

    /** Messages en échec après 3 essais, gardés pour analyse. */
    @Bean
    Queue releasedDlq() {
        return new Queue(RELEASED_DLQ, true);
    }

    @Bean
    Binding releasedBinding() {
        return BindingBuilder.bind(releasedQueue()).to(eventsExchange()).with(STOCK_RELEASED);
    }

    /** Messages en JSON. */
    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
