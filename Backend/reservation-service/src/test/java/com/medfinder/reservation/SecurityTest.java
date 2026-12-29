package com.medfinder.reservation;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 401 sans jeton, 403 sans le bon rôle ou la bonne ressource. */
class SecurityTest extends AbstractReservationTest {

    @Test
    void helloAndHealthArePublic() throws Exception {
        mvc.perform(get(URL + "/hello")).andExpect(status().isOk());
        mvc.perform(get("/actuator/info")).andExpect(status().isOk());
    }

    @Test
    void withoutTokenReturns401() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/alerts")).andExpect(status().isUnauthorized());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body(1)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rolesAreChecked() throws Exception {
        send(post(URL), pharmacist(), body(1)).andExpect(status().isForbidden());
        long id = createReservation();
        send(patch(URL + "/" + id + "/status"), patient(), "{\"status\": \"ACCEPTED\"}").andExpect(status().isForbidden());
    }

    @Test
    void otherUsersCannotReadOrChange() throws Exception {
        long id = createReservation();
        mvc.perform(get(URL + "/" + id).with(user("patient2", "PATIENT"))).andExpect(status().isForbidden());
        mvc.perform(get(URL + "/" + id).with(user("pharmacien2", "PHARMACIST"))).andExpect(status().isForbidden());
        mvc.perform(get(URL).param("pharmacyId", "1").with(patient())).andExpect(status().isForbidden());
        send(patch(URL + "/" + id + "/status"), user("pharmacien2", "PHARMACIST"), "{\"status\": \"ACCEPTED\"}")
                .andExpect(status().isForbidden());
    }
}
