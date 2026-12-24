package com.medfinder.reservation.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class PharmacyEventListener {

    private static final Logger log = LoggerFactory.getLogger(PharmacyEventListener.class);
    private static final int MAX_HISTORY = 100;

    private final CopyOnWriteArrayList<PharmacyEvent> receivedEvents = new CopyOnWriteArrayList<>();

    @RabbitListener(queues = "${app.rabbitmq.pharmacy-queue:medfinder.reservation.pharmacy.events}")
    public void onPharmacyEvent(PharmacyEvent event) {
        log.info("MS4 (reservation-service) received async event '{}' for pharmacyId={} ({}) active={} onDuty={}",
                event.eventType(), event.pharmacyId(), event.pharmacyName(), event.active(), event.onDuty());
        receivedEvents.add(0, event);
        while (receivedEvents.size() > MAX_HISTORY) {
            receivedEvents.remove(receivedEvents.size() - 1);
        }
    }

    public List<PharmacyEvent> getReceivedEvents() {
        return Collections.unmodifiableList(receivedEvents);
    }
}
