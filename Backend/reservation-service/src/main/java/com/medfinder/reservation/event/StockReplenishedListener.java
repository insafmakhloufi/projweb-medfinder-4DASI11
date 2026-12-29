package com.medfinder.reservation.event;

import com.medfinder.reservation.config.RabbitMQConfig;
import com.medfinder.reservation.service.AlertService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class StockReplenishedListener {

    private static final Logger log = LoggerFactory.getLogger(StockReplenishedListener.class);

    private final AlertService alertService;

    public StockReplenishedListener(AlertService alertService) {
        this.alertService = alertService;
    }

    /** Reçu deux fois, le message n'a d'effet qu'une fois : les alertes ne sont déjà plus ACTIVE. */
    @RabbitListener(queues = RabbitMQConfig.REPLENISHED_QUEUE)
    public void onStockReplenished(StockReplenishedEvent event) {
        log.info("Événement reçu : {}", event);
        alertService.triggerFor(event.pharmacyId(), event.medicineId());
    }
}
