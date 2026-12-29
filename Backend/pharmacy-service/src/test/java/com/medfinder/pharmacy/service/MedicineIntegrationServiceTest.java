package com.medfinder.pharmacy.service;

import com.medfinder.pharmacy.client.MedicineClient;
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

class MedicineIntegrationServiceTest {

    private static CircuitBreakerFactory<?, ?> createCircuitBreakerFactory() {
        return new Resilience4JCircuitBreakerFactory(
                CircuitBreakerRegistry.ofDefaults(),
                TimeLimiterRegistry.ofDefaults(),
                null,
                new Resilience4JConfigurationProperties()
        );
    }

    @Test
    void checkMedicineServiceSync_returnsUpWhenMedicineServiceResponds() {
        MedicineClient client = mock(MedicineClient.class);
        PharmacyService pharmacyService = mock(PharmacyService.class);
        CircuitBreakerFactory<?, ?> cbFactory = createCircuitBreakerFactory();

        when(client.hello()).thenReturn(Map.of("message", "hello I'm medicine-service", "instance", "8082"));

        MedicineIntegrationService service = new MedicineIntegrationService(client, pharmacyService, cbFactory);
        Map<String, Object> result = service.checkMedicineServiceSync();

        assertThat(result.get("status")).isEqualTo("UP");
        assertThat(result.get("target")).isEqualTo("medicine-service");
    }

    @Test
    void checkMedicineServiceSync_returnsDegradedFallbackWhenMedicineServiceDown() {
        MedicineClient client = mock(MedicineClient.class);
        PharmacyService pharmacyService = mock(PharmacyService.class);
        CircuitBreakerFactory<?, ?> cbFactory = createCircuitBreakerFactory();

        when(client.hello()).thenThrow(new RuntimeException("Connection refused"));

        MedicineIntegrationService service = new MedicineIntegrationService(client, pharmacyService, cbFactory);
        Map<String, Object> result = service.checkMedicineServiceSync();

        assertThat(result.get("status")).isEqualTo("DEGRADED");
    }
}
