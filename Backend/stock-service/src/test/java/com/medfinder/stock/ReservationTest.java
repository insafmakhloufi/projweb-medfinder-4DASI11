package com.medfinder.stock;

import com.medfinder.stock.dto.ReservationRequest;
import com.medfinder.stock.exception.InsufficientStockException;
import com.medfinder.stock.messaging.StockReleasedConsumer;
import com.medfinder.stock.messaging.StockReleasedEvent;
import com.medfinder.stock.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pas de @Transactional ici : on vérifie de vrais COMMIT et ROLLBACK. Médicaments 500 et plus. */
class ReservationTest extends AbstractStockTest {

    private static final String RESERVATIONS = "/internal/v1/stocks/reservations";

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private StockReleasedConsumer consumer;

    private ResultActions reserve(String reference, long pharmacyId, String lines) throws Exception {
        return mvc.perform(post(RESERVATIONS).with(user("patient1", "PATIENT"))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"reference": "%s", "pharmacyId": %d, "lines": [%s]}
                        """.formatted(reference, pharmacyId, lines)));
    }

    private void expectQuantity(long stockId, int quantity) throws Exception {
        mvc.perform(get(URL + "/" + stockId)).andExpect(jsonPath("$.quantity").value(quantity));
    }

    @Test
    void reservationDecrementsThenReleaseGivesBackOnce() throws Exception {
        long id = create(970, 500, 10, "4.800", 2);
        reserve("CMD-1", 970, "{\"medicineId\": 500, \"quantity\": 3}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lines[0].quantity").value(3))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(4.8));
        expectQuantity(id, 7);

        // le même message reçu deux fois ne rend les quantités qu'une fois
        StockReleasedEvent event = new StockReleasedEvent("e1", "stock.released", "CMD-1", Instant.now());
        consumer.onStockReleased(event);
        consumer.onStockReleased(event);
        expectQuantity(id, 10);
    }

    @Test
    void sameReferenceReturns409() throws Exception {
        long id = create(971, 501, 10, "1.000", 2);
        reserve("CMD-2", 971, "{\"medicineId\": 501, \"quantity\": 1}").andExpect(status().isCreated());
        reserve("CMD-2", 971, "{\"medicineId\": 501, \"quantity\": 1}").andExpect(status().isConflict());
        expectQuantity(id, 9);
    }

    @Test
    void insufficientStockCancelsTheWholeOrder() throws Exception {
        long first = create(972, 502, 10, "1.000", 2);
        long second = create(972, 503, 1, "1.000", 2);
        reserve("CMD-3", 972, "{\"medicineId\": 502, \"quantity\": 2}, {\"medicineId\": 503, \"quantity\": 2}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Stock insuffisant"));
        expectQuantity(first, 10);
        expectQuantity(second, 1);
    }

    @Test
    void neverOversells() throws Exception {
        long id = create(973, 504, 5, "1.000", 0);
        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Callable<Boolean>> orders = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            ReservationRequest request = new ReservationRequest("CMD-P" + i, 973L,
                    List.of(new ReservationRequest.Line(504L, 1)));
            orders.add(() -> {
                try {
                    reservationService.reserve(request);
                    return true;
                } catch (InsufficientStockException ex) {
                    return false;
                }
            });
        }
        int accepted = 0;
        for (Future<Boolean> result : pool.invokeAll(orders)) {
            accepted += result.get() ? 1 : 0;
        }
        pool.shutdown();
        assertEquals(5, accepted);
        expectQuantity(id, 0);
    }

    @Test
    void reservationNeedsToken() throws Exception {
        mvc.perform(post(RESERVATIONS).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownReleaseIsIgnored() {
        consumer.onStockReleased(new StockReleasedEvent("e2", "stock.released", "INCONNUE", Instant.now()));
    }
}
