package com.medfinder.stock.messaging;

import com.medfinder.stock.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class StockEventProducer {

    private static final Logger log = LoggerFactory.getLogger(StockEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public StockEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Publie après le COMMIT : on n'annonce jamais un réapprovisionnement annulé.
     * Si RabbitMQ est arrêté, le stock reste à jour mais l'événement est perdu (il faudrait une outbox).
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(StockReplenishedEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.STOCK_REPLENISHED, event);
            log.info("Événement publié : {}", event);
        } catch (AmqpException ex) {
            log.error("RabbitMQ indisponible, événement non publié : {}", event, ex);
        }
    }
}
