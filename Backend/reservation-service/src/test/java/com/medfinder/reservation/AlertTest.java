package com.medfinder.reservation;

import com.medfinder.reservation.event.StockReplenishedEvent;
import com.medfinder.reservation.event.StockReplenishedListener;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Alertes de retour en stock. */
class AlertTest extends AbstractReservationTest {

    private static final String ALERTS = "/api/v1/alerts";
    private static final String BODY = "{\"medicineId\": 3, \"pharmacyId\": 1}";

    @Autowired
    private StockReplenishedListener listener;

    private static StockReplenishedEvent replenished(long pharmacyId, long medicineId) {
        return new StockReplenishedEvent("e1", 3L, pharmacyId, medicineId, "Ventoline", 30);
    }

    @Test
    void createThenDuplicateReturns409() throws Exception {
        send(post(ALERTS), patient(), BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        send(post(ALERTS), patient(), BODY).andExpect(status().isConflict());
        send(post(ALERTS), user("patient2", "PATIENT"), BODY).andExpect(status().isCreated());
    }

    @Test
    void replenishedStockTriggersMatchingAlertsOnce() throws Exception {
        send(post(ALERTS), patient(), BODY).andExpect(status().isCreated());
        send(post(ALERTS), user("patient2", "PATIENT"), "{\"medicineId\": 3}").andExpect(status().isCreated());

        listener.onStockReplenished(replenished(2, 99));
        mvc.perform(get(ALERTS).with(patient())).andExpect(jsonPath("$[0].status").value("ACTIVE"));

        listener.onStockReplenished(replenished(1, 3));
        listener.onStockReplenished(replenished(1, 3));
        mvc.perform(get(ALERTS).with(patient())).andExpect(jsonPath("$[0].status").value("TRIGGERED"));
        verify(rabbitTemplate, times(2))
                .convertAndSend(eq("medfinder.events"), eq("alert.triggered"), any(Object.class));

        // une fois déclenchée, une nouvelle alerte est possible
        send(post(ALERTS), patient(), BODY).andExpect(status().isCreated());
    }

    @Test
    void cancelOnlyMyAlert() throws Exception {
        String json = send(post(ALERTS), patient(), BODY).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(json).get("id").asLong();
        mvc.perform(delete(ALERTS + "/" + id).with(user("patient2", "PATIENT"))).andExpect(status().isNotFound());
        mvc.perform(delete(ALERTS + "/" + id).with(patient())).andExpect(status().isNoContent());
        mvc.perform(get(ALERTS).with(patient())).andExpect(jsonPath("$[0].status").value("CANCELLED"));
    }

    @Test
    void pharmacistSeesAlertsOfHisPharmacy() throws Exception {
        send(post(ALERTS), patient(), BODY).andExpect(status().isCreated());
        mvc.perform(get(ALERTS).param("pharmacyId", "1").with(pharmacist())).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get(ALERTS).param("pharmacyId", "1").with(user("pharmacien2", "PHARMACIST")))
                .andExpect(status().isForbidden());
    }
}
