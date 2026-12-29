package com.medfinder.pharmacy.controller;

import com.medfinder.pharmacy.config.SecurityConfig;
import com.medfinder.pharmacy.service.PharmacyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PharmacyController.class)
@Import(SecurityConfig.class)
class PharmacyControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PharmacyService pharmacyService;

    @Test
    void createPharmacy_rejectsInvalidFields() throws Exception {
        String invalidJson = """
                {
                  "name": "",
                  "address": "12 Rue Test",
                  "city": "Tunis",
                  "phone": "abc",
                  "latitude": 120.0,
                  "longitude": 10.18,
                  "onDuty": true,
                  "pharmacistUsername": ""
                }
                """;

        mockMvc.perform(post("/api/v1/pharmacies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PHARMACIST")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.phone").exists())
                .andExpect(jsonPath("$.details.latitude").exists())
                .andExpect(jsonPath("$.details.pharmacistUsername").exists());
    }

    @Test
    void patchPharmacy_rejectsBlankStrings() throws Exception {
        mockMvc.perform(patch("/api/v1/pharmacies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PHARMACIST")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").exists());
    }

    @Test
    void createPharmacy_rejectsNumericPharmacistUsername() throws Exception {
        String invalidJson = """
                {
                  "name": "Pharmacie Centrale",
                  "address": "12 Rue Test",
                  "city": "Tunis",
                  "phone": "71123456",
                  "latitude": 36.80,
                  "longitude": 10.18,
                  "onDuty": true,
                  "pharmacistUsername": "12345"
                }
                """;

        mockMvc.perform(post("/api/v1/pharmacies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.pharmacistUsername").exists());
    }

    @Test
    void addSchedule_rejectsInvalidDayAndEmptyBody() throws Exception {
        mockMvc.perform(post("/api/v1/pharmacies/1/schedules")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PHARMACIST")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dayOfWeek": "FUNDAY",
                                  "openTime": "08:00:00",
                                  "closeTime": "18:00:00",
                                  "closedAllDay": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.dayOfWeek").exists());

        mockMvc.perform(post("/api/v1/pharmacies/1/schedules")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_PHARMACIST")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Request body is missing or contains invalid JSON / field formats"));
    }
}
