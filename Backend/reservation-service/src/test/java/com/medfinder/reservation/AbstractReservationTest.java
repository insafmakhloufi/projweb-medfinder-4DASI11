package com.medfinder.reservation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medfinder.reservation.client.MedicineClient;
import com.medfinder.reservation.client.MedicineDto;
import com.medfinder.reservation.client.PharmacyClient;
import com.medfinder.reservation.client.PharmacyDto;
import com.medfinder.reservation.client.StockClient;
import com.medfinder.reservation.client.StockReservationRequest;
import com.medfinder.reservation.client.StockReservationResponse;
import com.medfinder.reservation.repository.OrderRepository;
import com.medfinder.reservation.repository.StockAlertRepository;
import com.medfinder.reservation.repository.StockReleaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base commune : MS1, MS2, MS3 et RabbitMQ sont simulés, aucun outil à démarrer.
 * Toutes les pharmacies appartiennent à "pharmacien1" ; chaque médicament coûte 2.500.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class AbstractReservationTest {

    static final String URL = "/api/v1/reservations";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;
    @Autowired
    OrderRepository orderRepository;
    @Autowired
    StockAlertRepository alertRepository;
    @Autowired
    StockReleaseRepository releaseRepository;

    @MockitoBean
    MedicineClient medicineClient;
    @MockitoBean
    PharmacyClient pharmacyClient;
    @MockitoBean
    StockClient stockClient;
    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @BeforeEach
    void cleanDatabaseAndAnswer() {
        orderRepository.deleteAll();
        alertRepository.deleteAll();
        releaseRepository.deleteAll();
        when(medicineClient.findById(anyLong()))
                .thenAnswer(call -> new MedicineDto(call.getArgument(0), "Doliprane 1000 mg"));
        when(pharmacyClient.findById(anyLong()))
                .thenAnswer(call -> new PharmacyDto(call.getArgument(0), "Pharmacie Centrale", "pharmacien1", true));
        when(stockClient.reserve(any())).thenAnswer(call -> {
            StockReservationRequest request = call.getArgument(0);
            return new StockReservationResponse(request.reference(), request.pharmacyId(),
                    request.lines().stream().map(line -> new StockReservationResponse.Line(1L, line.medicineId(),
                            "Doliprane 1000 mg", line.quantity(), new BigDecimal("2.500"))).toList());
        });
    }

    static RequestPostProcessor user(String username, String role) {
        return jwt().jwt(token -> token.claim("preferred_username", username))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    static RequestPostProcessor patient() {
        return user("patient1", "PATIENT");
    }

    static RequestPostProcessor pharmacist() {
        return user("pharmacien1", "PHARMACIST");
    }

    static String body(int quantity) {
        return "{\"pharmacyId\": 1, \"lines\": [{\"medicineId\": 1, \"quantity\": " + quantity + "}]}";
    }

    ResultActions send(MockHttpServletRequestBuilder request, RequestPostProcessor user, String json) throws Exception {
        return mvc.perform(request.with(user).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** Crée une réservation de patient1 et renvoie son identifiant. */
    long createReservation() throws Exception {
        String json = send(post(URL), patient(), body(2)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }
}
