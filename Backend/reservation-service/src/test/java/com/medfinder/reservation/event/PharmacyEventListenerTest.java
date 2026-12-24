package com.medfinder.reservation.event;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PharmacyEventListenerTest {

    @Test
    void onPharmacyEvent_storesLatestReceivedEvents() {
        PharmacyEventListener listener = new PharmacyEventListener();
        PharmacyEvent event = new PharmacyEvent(
                "pharmacy.validated",
                "pharmacy-service",
                2L,
                "Pharmacie El Amen",
                "Sousse",
                false,
                true,
                "ferdaous",
                Instant.now()
        );

        listener.onPharmacyEvent(event);

        assertThat(listener.getReceivedEvents()).containsExactly(event);
    }
}
