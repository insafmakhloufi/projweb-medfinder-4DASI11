package com.medfinder.stock.messaging;

import com.medfinder.stock.config.RabbitMQConfig;
import com.medfinder.stock.service.ReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class StockReleasedConsumer {

    private static final Logger log = LoggerFactory.getLogger(StockReleasedConsumer.class);

    private final ReservationService reservationService;

    public StockReleasedConsumer(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @RabbitListener(queues = RabbitMQConfig.RELEASED_QUEUE)
    public void onStockReleased(StockReleasedEvent event) {
        log.info("Événement reçu : {}", event);
        reservationService.release(event.reference());
    }
}
