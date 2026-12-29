package com.medfinder.reservation;

import com.medfinder.reservation.entity.OrderStatus;
import com.medfinder.reservation.service.ReservationExpirationJob;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Côté pharmacien : cycle de vie d'une réservation, et expiration automatique. */
class ReservationStatusTest extends AbstractReservationTest {

    @Autowired
    private ReservationExpirationJob expirationJob;

    private ResultActions change(long id, String json) throws Exception {
        return send(patch(URL + "/" + id + "/status"), pharmacist(), json);
    }

    @Test
    void fullLifecycleUntilPickup() throws Exception {
        long id = createReservation();
        String code = orderRepository.findById(id).orElseThrow().getPickupCode();
        change(id, "{\"status\": \"ACCEPTED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.pickupCode").isEmpty());
        change(id, "{\"status\": \"READY\"}").andExpect(status().isOk());
        change(id, "{\"status\": \"PICKED_UP\"}").andExpect(status().isBadRequest());
        change(id, "{\"status\": \"PICKED_UP\", \"pickupCode\": \"MF-FAUX\"}").andExpect(status().isBadRequest());
        change(id, "{\"status\": \"PICKED_UP\", \"pickupCode\": \"" + code + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKED_UP"));
        assertEquals(0, releaseRepository.count());
    }

    @Test
    void refusalReleasesStock() throws Exception {
        long id = createReservation();
        change(id, "{\"status\": \"REFUSED\"}").andExpect(status().isOk());
        assertEquals(1, releaseRepository.count());
        change(id, "{\"status\": \"ACCEPTED\"}").andExpect(status().isConflict());
    }

    @Test
    void forbiddenTransitions() throws Exception {
        long id = createReservation();
        change(id, "{\"status\": \"READY\"}").andExpect(status().isConflict());
        change(id, "{\"status\": \"CANCELLED\"}").andExpect(status().isBadRequest());
        change(id, "{}").andExpect(status().isBadRequest());
    }

    @Test
    void acceptedReservationCannotBeCancelledByPatient() throws Exception {
        long id = createReservation();
        change(id, "{\"status\": \"ACCEPTED\"}").andExpect(status().isOk());
        mvc.perform(delete(URL + "/" + id).with(patient())).andExpect(status().isConflict());
    }

    @Test
    void pharmacistSeesReceivedReservationsWithoutCode() throws Exception {
        createReservation();
        mvc.perform(get(URL).param("pharmacyId", "1").with(pharmacist()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].pickupCode").isEmpty());
        mvc.perform(get(URL).with(pharmacist())).andExpect(status().isBadRequest());
    }

    @Test
    void oldPendingReservationExpires() throws Exception {
        long pending = createReservation();
        long accepted = createReservation();
        change(accepted, "{\"status\": \"ACCEPTED\"}").andExpect(status().isOk());
        expirationJob.expireBefore(Instant.now().plusSeconds(60));
        assertEquals(OrderStatus.CANCELLED, orderRepository.findById(pending).orElseThrow().getStatus());
        assertEquals(OrderStatus.ACCEPTED, orderRepository.findById(accepted).orElseThrow().getStatus());
        assertEquals(1, releaseRepository.count());
    }
}
