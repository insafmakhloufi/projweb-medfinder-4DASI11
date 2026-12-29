package com.medfinder.reservation.service;

import com.medfinder.reservation.entity.OrderStatus;
import com.medfinder.reservation.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;

/** Libère le stock des réservations sans réponse (PENDING) ou jamais retirées (READY). */
@Component
public class ReservationExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpirationJob.class);

    private final OrderRepository orderRepository;
    private final ReservationStore store;
    private final Duration maxAge;

    public ReservationExpirationJob(OrderRepository orderRepository, ReservationStore store,
                                    @Value("${app.reservation.expiration}") Duration maxAge) {
        this.orderRepository = orderRepository;
        this.store = store;
        this.maxAge = maxAge;
    }

    @Scheduled(fixedDelayString = "${app.reservation.expiration-check-ms}",
            initialDelayString = "${app.reservation.expiration-check-ms}")
    public void expireOldReservations() {
        expireBefore(Instant.now().minus(maxAge));
    }

    public void expireBefore(Instant limit) {
        for (Long id : orderRepository.findIdsNotUpdatedSince(
                EnumSet.of(OrderStatus.PENDING, OrderStatus.READY), limit)) {
            try {
                store.expire(id);
                log.info("Réservation {} expirée", id);
            } catch (OptimisticLockingFailureException ex) {
                log.info("Réservation {} modifiée entre-temps, non expirée", id);
            }
        }
    }
}
