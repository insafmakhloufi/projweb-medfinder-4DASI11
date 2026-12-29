package com.medfinder.reservation;

import org.springframework.amqp.AmqpConnectException;
import com.medfinder.reservation.entity.StockRelease;
import com.medfinder.reservation.service.StockReleaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Les quantités à rendre à MS3 ne sont pas perdues si RabbitMQ est arrêté. */
class StockReleaseTest extends AbstractReservationTest {

    @Autowired
    private StockReleaseService releaseService;

    @Test
    void releaseIsKeptUntilRabbitAnswers() {
        releaseRepository.save(new StockRelease("ref-1"));
        doThrow(new AmqpConnectException(new RuntimeException("arrêté")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        releaseService.publishPending();
        assertEquals(1, releaseRepository.count());

        doNothing().when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        releaseService.publishPending();
        assertEquals(0, releaseRepository.count());
        verify(rabbitTemplate, times(2))
                .convertAndSend(eq("medfinder.events"), eq("stock.released"), any(Object.class));
    }
}
