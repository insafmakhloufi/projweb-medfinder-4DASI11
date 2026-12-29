package com.medfinder.reservation.event;

/** Événement publié par MS4. eventType sert aussi de clé de routage RabbitMQ. */
public interface DomainEvent {

    String eventType();
}
