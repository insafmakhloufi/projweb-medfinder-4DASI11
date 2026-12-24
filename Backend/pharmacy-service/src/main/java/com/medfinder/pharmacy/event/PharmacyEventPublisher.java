package com.medfinder.pharmacy.event;

import com.medfinder.pharmacy.entity.Pharmacy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class PharmacyEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PharmacyEventPublisher.class);
    private static final String SOURCE = "pharmacy-service";

    private final RabbitTemplate rabbitTemplate;
    private final String exchangeName;

    public PharmacyEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.exchange:medfinder.events}") String exchangeName) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchangeName = exchangeName;
    }

    public void publish(String eventType, Pharmacy pharmacy) {
        PharmacyEvent event = new PharmacyEvent(
                eventType,
                SOURCE,
                pharmacy.getId(),
                pharmacy.getName(),
                pharmacy.getCity(),
                pharmacy.isOnDuty(),
                pharmacy.isActive(),
                pharmacy.getPharmacistUsername(),
                Instant.now()
        );

        try {
            rabbitTemplate.convertAndSend(exchangeName, eventType, event);
            log.info("Published RabbitMQ event '{}' for pharmacyId={} on exchange '{}'",
                    eventType, pharmacy.getId(), exchangeName);
        } catch (AmqpException ex) {
            log.warn("Failed to publish RabbitMQ event '{}' for pharmacyId={}: {}",
                    eventType, pharmacy.getId(), ex.getMessage());
        }
    }
}
