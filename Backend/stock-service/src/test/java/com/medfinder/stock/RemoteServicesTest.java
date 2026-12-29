package com.medfinder.stock;

import com.medfinder.stock.exception.RemoteNotFoundException;
import com.medfinder.stock.exception.RemoteServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Comportement de MS3 quand MS1 ou MS2 échouent. */
@Transactional
class RemoteServicesTest extends AbstractStockTest {

    private static RemoteServiceException unavailable() {
        return new RemoteServiceException(HttpStatus.SERVICE_UNAVAILABLE, "indisponible", null);
    }

    private ResultActions addStock() throws Exception {
        return mvc.perform(post(URL).with(pharmacist()).contentType(MediaType.APPLICATION_JSON)
                .content(body(930, 1, 1, "1.000", 0)));
    }

    @Test
    void unknownMedicineReturns404() throws Exception {
        doThrow(new RemoteNotFoundException("Médicament introuvable")).when(medicineClient).findById(anyLong());
        addStock().andExpect(status().isNotFound());
    }

    @Test
    void medicineServiceDownReturns503() throws Exception {
        doThrow(unavailable()).when(medicineClient).findById(anyLong());
        addStock().andExpect(status().isServiceUnavailable());
    }

    @Test
    void pharmacyServiceDownBlocksWrites() throws Exception {
        doThrow(unavailable()).when(pharmacyClient).findById(anyLong());
        addStock().andExpect(status().isServiceUnavailable());
    }

    @Test
    void detailShowsPharmacyWithoutItsAccount() throws Exception {
        mvc.perform(get(URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pharmacy.name").value("Pharmacie test"))
                .andExpect(jsonPath("$.pharmacy.pharmacistUsername").doesNotExist());
    }

    @Test
    void pharmacyServiceDownGivesDegradedDetail() throws Exception {
        doThrow(unavailable()).when(pharmacyClient).findById(anyLong());
        mvc.perform(get(URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(40))
                .andExpect(jsonPath("$.pharmacy").isEmpty());
    }
}
