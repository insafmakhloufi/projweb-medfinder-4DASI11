package com.medfinder.stock;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 401 sans jeton, 403 sans le bon rôle ou la bonne pharmacie. */
@Transactional
class SecurityTest extends AbstractStockTest {

    @Test
    void availabilityIsPublic() throws Exception {
        mvc.perform(get(URL).param("medicineId", "1")).andExpect(status().isOk());
        mvc.perform(get(URL + "/1")).andExpect(status().isOk());
    }

    @Test
    void pharmacyStockNeedsPharmacist() throws Exception {
        mvc.perform(get(URL).param("pharmacyId", "1")).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).param("pharmacyId", "1").with(user("patient1", "PATIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void writeWithoutTokenReturns401() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body(920, 1, 1, "1.000", 0)))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete(URL + "/1")).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/1/movements")).andExpect(status().isUnauthorized());
    }

    @Test
    void patientCannotWrite() throws Exception {
        mvc.perform(post(URL).with(user("patient1", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body(921, 1, 1, "1.000", 0)))
                .andExpect(status().isForbidden());
    }

    @Test
    void otherPharmacistCannotWrite() throws Exception {
        mvc.perform(post(URL).with(user("pharmacien2", "PHARMACIST"))
                        .contentType(MediaType.APPLICATION_JSON).content(body(922, 1, 1, "1.000", 0)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Accès refusé"));
        mvc.perform(delete(URL + "/1").with(user("pharmacien2", "PHARMACIST")))
                .andExpect(status().isForbidden());
    }

    @Test
    void loggersNeedAdmin() throws Exception {
        mvc.perform(get("/actuator/loggers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/loggers").with(pharmacist())).andExpect(status().isForbidden());
    }
}
