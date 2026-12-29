package com.medfinder.medicine;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Utilise les données de data.sql ; @Transactional annule les changements après chaque test. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MedicineCrudTest {

    private static final String URL = "/api/v1/medicines";

    @Autowired
    private MockMvc mvc;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static String body(String name, String price, long categoryId) {
        return """
                {"name": "%s", "activeIngredient": "Paracétamol", "dosage": "500 mg", "form": "GELULE",
                 "manufacturer": "Adwya", "price": %s, "prescriptionRequired": false, "categoryId": %d}
                """.formatted(name, price, categoryId);
    }

    @Test
    void searchByNameOrActiveIngredient() throws Exception {
        mvc.perform(get(URL).param("q", "DOLIPRANE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(1));
        mvc.perform(get(URL).param("q", "paracétamol"))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void searchWithoutTextReturnsPages() throws Exception {
        mvc.perform(get(URL).param("size", "2").param("page", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void searchFilteredByCategory() throws Exception {
        mvc.perform(get(URL).param("categoryId", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get(URL).param("categoryId", "1").param("q", "effer"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    /** Contrat lu par stock-service et reservation-service. */
    @Test
    void detailReturnsIdAndName() throws Exception {
        mvc.perform(get(URL + "/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Doliprane 1000 mg"))
                .andExpect(jsonPath("$.category.name").value("Antalgique"));
        mvc.perform(get(URL + "/999")).andExpect(status().isNotFound());
    }

    @Test
    void alternativesHaveTheSameActiveIngredient() throws Exception {
        mvc.perform(get(URL + "/1/alternatives")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Efferalgan 1000 mg"));
        mvc.perform(get(URL + "/999/alternatives")).andExpect(status().isNotFound());
    }

    @Test
    void adminCreatesMedicine() throws Exception {
        mvc.perform(post(URL).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Panadol 500 mg", "1.900", 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.form").value("GELULE"));
    }

    @Test
    void duplicateNameIsRefused() throws Exception {
        mvc.perform(post(URL).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body("doliprane 1000 MG", "1.900", 1)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidDataIsRefused() throws Exception {
        mvc.perform(post(URL).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body("", "-1", 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());
        mvc.perform(post(URL).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Panadol", "1.9", 1).replace("GELULE", "INCONNU")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownCategoryIsRefused() throws Exception {
        mvc.perform(post(URL).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Panadol", "1.9", 999)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminUpdatesMedicine() throws Exception {
        mvc.perform(put(URL + "/1").with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Doliprane 1000 mg", "2.500", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(2.5));
        mvc.perform(put(URL + "/999").with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Autre", "2.500", 1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminDeletesMedicine() throws Exception {
        mvc.perform(delete(URL + "/5").with(role("ADMIN"))).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/5")).andExpect(status().isNotFound());
    }

    @Test
    void writingNeedsTheAdminRole() throws Exception {
        String json = body("Panadol", "1.9", 1);
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(URL).with(role("PATIENT")).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/1").with(role("PHARMACIST"))).andExpect(status().isForbidden());
    }
}
