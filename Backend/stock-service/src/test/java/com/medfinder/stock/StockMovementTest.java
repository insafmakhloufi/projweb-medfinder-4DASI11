package com.medfinder.stock;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests de /api/v1/stocks/{id}/movements (chaque test est annulé à la fin grâce à @Transactional). */
@Transactional
class StockMovementTest extends AbstractStockTest {

    private long createStock(long pharmacyId, int quantity) throws Exception {
        return create(pharmacyId, 1, quantity, "2.500", 5);
    }

    private ResultActions postMovement(long stockId, String body) throws Exception {
        return mvc.perform(post(URL + "/" + stockId + "/movements").with(pharmacist())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions history(long stockId) throws Exception {
        return mvc.perform(get(URL + "/" + stockId + "/movements").with(pharmacist()));
    }

    @Test
    void restockIncreasesQuantityAndIsTraced() throws Exception {
        long id = createStock(950, 10);
        postMovement(id, "{\"type\": \"RESTOCK\", \"quantity\": 30, \"reference\": \"BL-001\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stockId").value(id))
                .andExpect(jsonPath("$.type").value("RESTOCK"))
                .andExpect(jsonPath("$.quantity").value(30))
                .andExpect(jsonPath("$.reference").value("BL-001"))
                .andExpect(jsonPath("$.createdAt").exists());
        mvc.perform(get(URL + "/" + id)).andExpect(jsonPath("$.quantity").value(40));
        history(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].type").value("RESTOCK"))
                .andExpect(jsonPath("$[1].type").value("INITIAL"))
                .andExpect(jsonPath("$[1].quantity").value(10));
    }

    @Test
    void patchQuantityCreatesAdjustment() throws Exception {
        long id = createStock(951, 10);
        mvc.perform(patch(URL + "/" + id).with(pharmacist()).contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 4}"))
                .andExpect(status().isOk());
        history(id)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].type").value("ADJUSTMENT"))
                .andExpect(jsonPath("$[0].quantity").value(-6));
    }

    @Test
    void patchPriceOnlyCreatesNoMovement() throws Exception {
        long id = createStock(952, 10);
        mvc.perform(patch(URL + "/" + id).with(pharmacist()).contentType(MediaType.APPLICATION_JSON).content("{\"price\": 3.100}"))
                .andExpect(status().isOk());
        history(id).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void invalidMovementsReturn400() throws Exception {
        long id = createStock(953, 10);
        postMovement(id, "{\"type\": \"RESTOCK\", \"quantity\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists());
        postMovement(id, "{\"quantity\": 5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.type").exists());
        postMovement(id, "{\"type\": \"ORDER\", \"quantity\": 5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Mouvement invalide"));
        postMovement(id, "{\"type\": \"RESTOCK\", \"quantity\": 2147483647}")
                .andExpect(status().isBadRequest());
        mvc.perform(get(URL + "/" + id)).andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    void unknownStockReturns404() throws Exception {
        postMovement(999999, "{\"type\": \"RESTOCK\", \"quantity\": 5}").andExpect(status().isNotFound());
        history(999999).andExpect(status().isNotFound());
    }

    @Test
    void deleteStockAlsoDeletesItsHistory() throws Exception {
        long id = createStock(954, 10);
        postMovement(id, "{\"type\": \"RESTOCK\", \"quantity\": 5}").andExpect(status().isCreated());
        mvc.perform(delete(URL + "/" + id).with(pharmacist())).andExpect(status().isNoContent());
        history(id).andExpect(status().isNotFound());
    }

    @Test
    void demoStocksHaveAnInitialMovement() throws Exception {
        history(1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("INITIAL"))
                .andExpect(jsonPath("$[0].quantity").value(40));
    }
}
