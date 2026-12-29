package com.medfinder.reservation.service;

import com.medfinder.reservation.config.RabbitMQConfig;
import com.medfinder.reservation.entity.StockRelease;
import com.medfinder.reservation.event.StockReleasedEvent;
import com.medfinder.reservation.repository.StockReleaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Rend à MS3 les quantités des réservations refusées, annulées, modifiées ou expirées. */
@Service
public class StockReleaseService {

    private static final Logger log = LoggerFactory.getLogger(StockReleaseService.class);

    private final StockReleaseRepository releaseRepository;
    private final RabbitTemplate rabbitTemplate;

    public StockReleaseService(StockReleaseRepository releaseRepository, RabbitTemplate rabbitTemplate) {
        this.releaseRepository = releaseRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Publie les libérations en attente. Envoyée deux fois, une référence n'est libérée qu'une fois par MS3. */
    @Scheduled(fixedDelayString = "${app.release.delay-ms}", initialDelayString = "${app.release.delay-ms}")
    public void publishPending() {
        for (StockRelease release : releaseRepository.findTop100ByOrderByCreatedAtAsc()) {
            try {
                send(release.getReference());
            } catch (AmqpException ex) {
                log.warn("RabbitMQ indisponible, libération du stock reportée : {}", ex.getMessage());
                return;
            }
            releaseRepository.deleteById(release.getReference());
        }
    }

    /** Compensation : MS3 a peut-être réservé, mais la réservation n'a pas pu être enregistrée ici. */
    public void compensate(String reference) {
        try {
            send(reference);
        } catch (AmqpException ex) {
            releaseRepository.save(new StockRelease(reference));
        }
    }

    private void send(String reference) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.STOCK_RELEASED,
                StockReleasedEvent.of(reference));
        log.info("stock.released publié pour la référence {}", reference);
    }
}
