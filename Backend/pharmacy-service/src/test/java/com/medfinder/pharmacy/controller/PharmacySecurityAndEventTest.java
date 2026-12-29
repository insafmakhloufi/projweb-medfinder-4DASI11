package com.medfinder.pharmacy.controller;

import com.medfinder.pharmacy.config.KeycloakRoleConverter;
import com.medfinder.pharmacy.config.SecurityConfig;
import com.medfinder.pharmacy.dto.PharmacyResponse;
import com.medfinder.pharmacy.entity.Pharmacy;
import com.medfinder.pharmacy.event.PharmacyEvent;
import com.medfinder.pharmacy.event.PharmacyEventPublisher;
import com.medfinder.pharmacy.service.PharmacyService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PharmacyController.class)
@Import(SecurityConfig.class)
class PharmacySecurityAndEventTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PharmacyService pharmacyService;

    @Test
    void unauthenticatedRequestToProtectedEndpoint_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/pharmacies"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void patientCanGetPharmacies_butCannotCreateOrDelete() throws Exception {
        when(pharmacyService.getPharmacies(null, null, null, null, null, null))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/pharmacies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT"))))
                .andExpect(status().isOk());

        String validBody = """
                {
                  "name": "Pharmacie Centrale",
                  "address": "12 Rue Bourguiba",
                  "city": "Tunis",
                  "phone": "71123456",
                  "latitude": 36.80,
                  "longitude": 10.18,
                  "onDuty": true,
                  "pharmacistUsername": "ferdaous"
                }
                """;

        mockMvc.perform(post("/api/v1/pharmacies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/pharmacies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PATIENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void pharmacistCanCreate_butCannotDelete() throws Exception {
        PharmacyResponse response = new PharmacyResponse(
                1L, "Pharmacie Centrale", "12 Rue Bourguiba", "Tunis", "71123456",
                36.80, 10.18, true, "ferdaous", false, List.of());
        when(pharmacyService.createPharmacy(any())).thenReturn(response);

        String validBody = """
                {
                  "name": "Pharmacie Centrale",
                  "address": "12 Rue Bourguiba",
                  "city": "Tunis",
                  "phone": "71123456",
                  "latitude": 36.80,
                  "longitude": 10.18,
                  "onDuty": true,
                  "pharmacistUsername": "ferdaous"
                }
                """;

        mockMvc.perform(post("/api/v1/pharmacies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PHARMACIST")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/pharmacies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PHARMACIST"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanDeletePharmacy() throws Exception {
        mockMvc.perform(delete("/api/v1/pharmacies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void keycloakRoleConverter_extractsRealmAccessRoles() {
        Jwt jwt = new Jwt(
                "token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "RS256"),
                Map.of(
                        "preferred_username", "ferdaous",
                        "realm_access", Map.of("roles", List.of("pharmacist", "ADMIN"))
                )
        );

        KeycloakRoleConverter converter = new KeycloakRoleConverter();
        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_PHARMACIST", "ROLE_ADMIN");
    }

    @Test
    void pharmacyEventPublisher_sendsEventToRabbitMqExchange() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        PharmacyEventPublisher publisher = new PharmacyEventPublisher(rabbitTemplate, "medfinder.events");

        Pharmacy pharmacy = new Pharmacy();
        pharmacy.setId(5L);
        pharmacy.setName("Pharmacie Centrale");
        pharmacy.setCity("Tunis");
        pharmacy.setOnDuty(true);
        pharmacy.setActive(false);
        pharmacy.setPharmacistUsername("ferdaous");

        publisher.publish("pharmacy.created", pharmacy);

        ArgumentCaptor<PharmacyEvent> eventCaptor = ArgumentCaptor.forClass(PharmacyEvent.class);
        verify(rabbitTemplate).convertAndSend(eq("medfinder.events"), eq("pharmacy.created"), eventCaptor.capture());
        PharmacyEvent sent = eventCaptor.getValue();
        assertThat(sent.eventType()).isEqualTo("pharmacy.created");
        assertThat(sent.source()).isEqualTo("pharmacy-service");
        assertThat(sent.pharmacyId()).isEqualTo(5L);
        assertThat(sent.pharmacyName()).isEqualTo("Pharmacie Centrale");
    }
}
