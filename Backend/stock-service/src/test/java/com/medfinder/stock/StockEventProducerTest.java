package com.medfinder.stock;

import com.medfinder.stock.messaging.StockEventProducer;
import com.medfinder.stock.messaging.StockReplenishedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class StockEventProducerTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final StockEventProducer producer = new StockEventProducer(rabbitTemplate);
    private final StockReplenishedEvent event = new StockReplenishedEvent("e1", "stock.replenished",
            17L, 1L, 9L, "Doliprane 1000 mg", 30, Instant.now());

    @Test
    void publishesOnTheSharedExchange() {
        producer.publish(event);
        verify(rabbitTemplate).convertAndSend("medfinder.events", "stock.replenished", event);
    }

    @Test
    void brokerDownDoesNotBreakTheRestock() {
        doThrow(new AmqpConnectException(new RuntimeException("arrêté")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        producer.publish(event);
    }
}
