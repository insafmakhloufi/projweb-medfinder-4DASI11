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
class CategoryCrudTest {

    private static final String URL = "/api/v1/categories";

    @Autowired
    private MockMvc mvc;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void listAndDetailArePublic() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get(URL + "/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Antalgique"));
        mvc.perform(get(URL + "/999")).andExpect(status().isNotFound());
    }

    @Test
    void adminCreatesCategoryOnlyOnce() throws Exception {
        mvc.perform(post(URL).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Dermatologie\"}")).andExpect(status().isCreated());
        mvc.perform(post(URL).with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"dermatologie\"}")).andExpect(status().isConflict());
    }

    @Test
    void adminRenamesCategory() throws Exception {
        mvc.perform(put(URL + "/1").with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Douleur\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Douleur"));
    }

    @Test
    void categoryWithMedicinesIsNotDeleted() throws Exception {
        mvc.perform(delete(URL + "/1").with(role("ADMIN"))).andExpect(status().isConflict());
    }

    @Test
    void writingNeedsTheAdminRole() throws Exception {
        mvc.perform(delete(URL + "/1")).andExpect(status().isUnauthorized());
        mvc.perform(delete(URL + "/1").with(role("PATIENT"))).andExpect(status().isForbidden());
    }
}
