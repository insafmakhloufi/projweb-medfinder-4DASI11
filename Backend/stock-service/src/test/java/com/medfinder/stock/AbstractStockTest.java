package com.medfinder.stock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medfinder.stock.client.MedicineClient;
import com.medfinder.stock.client.MedicineDto;
import com.medfinder.stock.client.PharmacyClient;
import com.medfinder.stock.client.PharmacyDto;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base commune : MS1 et MS2 sont simulés, toutes les pharmacies appartiennent à "pharmacien1".
 * Aucun besoin de PostgreSQL, RabbitMQ, Keycloak ni Eureka pour lancer les tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class AbstractStockTest {

    static final String URL = "/api/v1/stocks";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @MockitoBean
    MedicineClient medicineClient;

    @MockitoBean
    PharmacyClient pharmacyClient;

    @BeforeEach
    void remoteServicesAnswer() {
        when(medicineClient.findById(anyLong()))
                .thenAnswer(call -> new MedicineDto(call.getArgument(0), "Médicament test"));
        when(pharmacyClient.findById(anyLong()))
                .thenAnswer(call -> new PharmacyDto(call.getArgument(0), "Pharmacie test", "Rue 1", "Tunis",
                        "71000000", "pharmacien1"));
    }

    static RequestPostProcessor user(String username, String role) {
        return jwt().jwt(token -> token.claim("preferred_username", username))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    static RequestPostProcessor pharmacist() {
        return user("pharmacien1", "PHARMACIST");
    }

    static String body(long pharmacyId, long medicineId, int quantity, String price, int threshold) {
        return """
                {"pharmacyId": %d, "medicineId": %d, "quantity": %d, "price": %s, "alertThreshold": %d}
                """.formatted(pharmacyId, medicineId, quantity, price, threshold);
    }

    long create(long pharmacyId, long medicineId, int quantity, String price, int threshold) throws Exception {
        String json = mvc.perform(post(URL).with(pharmacist()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(pharmacyId, medicineId, quantity, price, threshold)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }
}
