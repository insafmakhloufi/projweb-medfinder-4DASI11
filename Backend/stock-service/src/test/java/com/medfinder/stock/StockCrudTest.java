package com.medfinder.stock;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests du CRUD /api/v1/stocks (chaque test est annulé à la fin grâce à @Transactional). */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Transactional
class StockCrudTest {

    private static final String URL = "/api/v1/stocks";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private String body(long pharmacyId, long medicineId, int quantity, String price, int threshold) {
        return """
                {"pharmacyId": %d, "medicineId": %d, "quantity": %d, "price": %s, "alertThreshold": %d}
                """.formatted(pharmacyId, medicineId, quantity, price, threshold);
    }

    private long create(long pharmacyId, long medicineId, int quantity, String price, int threshold) throws Exception {
        String json = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body(pharmacyId, medicineId, quantity, price, threshold)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(json);
        return node.get("id").asLong();
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body(900, 1, 20, "3.500", 5)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(URL + "/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.pharmacyId").value(900))
                .andExpect(jsonPath("$.quantity").value(20))
                .andExpect(jsonPath("$.price").value(3.5))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.lowStock").value(false));
    }

    @Test
    void createDuplicateReturns409() throws Exception {
        create(901, 1, 10, "2.000", 3);
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body(901, 1, 5, "2.100", 3)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Stock déjà existant"));
    }

    @Test
    void createInvalidReturns400WithFieldErrors() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pharmacyId": 902, "quantity": -1, "price": 0, "alertThreshold": 2}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.medicineId").exists())
                .andExpect(jsonPath("$.errors.quantity").exists())
                .andExpect(jsonPath("$.errors.price").exists());
    }

    @Test
    void getByIdReturns200() throws Exception {
        long id = create(903, 2, 7, "4.000", 10);
        mvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.medicineId").value(2))
                .andExpect(jsonPath("$.lowStock").value(true));
    }

    @Test
    void getUnknownIdReturns404() throws Exception {
        mvc.perform(get(URL + "/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Stock introuvable"));
    }

    @Test
    void filterByMedicineIsSortedByPrice() throws Exception {
        create(904, 77, 3, "9.000", 1);
        create(905, 77, 3, "6.500", 1);
        create(906, 77, 3, "7.250", 1);
        mvc.perform(get(URL).param("medicineId", "77"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].pharmacyId").value(905))
                .andExpect(jsonPath("$[1].pharmacyId").value(906))
                .andExpect(jsonPath("$[2].pharmacyId").value(904));
    }

    @Test
    void filterByPharmacy() throws Exception {
        create(907, 1, 3, "2.000", 1);
        create(907, 2, 3, "3.000", 1);
        mvc.perform(get(URL).param("pharmacyId", "907"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void patchUpdatesOnlySentFields() throws Exception {
        long id = create(908, 1, 10, "5.000", 3);
        mvc.perform(patch(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(0))
                .andExpect(jsonPath("$.price").value(5.0))
                .andExpect(jsonPath("$.alertThreshold").value(3))
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void patchInvalidReturns400() throws Exception {
        long id = create(909, 1, 10, "5.000", 3);
        mvc.perform(patch(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": -5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchUnknownIdReturns404() throws Exception {
        mvc.perform(patch(URL + "/999999").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204ThenGetReturns404() throws Exception {
        long id = create(910, 1, 1, "1.000", 0);
        mvc.perform(delete(URL + "/" + id)).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/" + id)).andExpect(status().isNotFound());
        mvc.perform(delete(URL + "/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void demoDataIsLoaded() throws Exception {
        mvc.perform(get(URL).param("medicineId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].price").value(2.2));
    }

    @Test
    void helloStillWorks() throws Exception {
        mvc.perform(get(URL + "/hello"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("hello I'm stock-service"));
    }
}
