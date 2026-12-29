package com.medfinder.reservation.service;

import com.medfinder.reservation.client.PharmacyClient;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigurationProperties;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PharmacyIntegrationServiceTest {

    private static CircuitBreakerFactory<?, ?> createCircuitBreakerFactory() {
        return new Resilience4JCircuitBreakerFactory(
                CircuitBreakerRegistry.ofDefaults(),
                TimeLimiterRegistry.ofDefaults(),
                null,
                new Resilience4JConfigurationProperties()
        );
    }

    @Test
    void getPharmacySync_returnsPharmacyWhenMs1Responds() {
        PharmacyClient client = mock(PharmacyClient.class);
        CircuitBreakerFactory<?, ?> cbFactory = createCircuitBreakerFactory();

        when(client.getPharmacyById(1L)).thenReturn(Map.of("id", 1L, "name", "Pharmacie Centrale"));

        PharmacyIntegrationService service = new PharmacyIntegrationService(client, cbFactory);
        Map<String, Object> result = service.getPharmacySync(1L);

        assertThat(result.get("status")).isEqualTo("OK");
        assertThat(result.get("target")).isEqualTo("pharmacy-service");
    }

    @Test
    void getPharmacySync_returnsDegradedModeWhenMs1Fails() {
        PharmacyClient client = mock(PharmacyClient.class);
        CircuitBreakerFactory<?, ?> cbFactory = createCircuitBreakerFactory();

        when(client.getPharmacyById(1L)).thenThrow(new RuntimeException("Connection refused"));

        PharmacyIntegrationService service = new PharmacyIntegrationService(client, cbFactory);
        Map<String, Object> result = service.getPharmacySync(1L);

        assertThat(result.get("status")).isEqualTo("DEGRADED");
        assertThat(result.get("pharmacyName")).isEqualTo("Pharmacie indisponible (mode dégradé)");
    }
}
