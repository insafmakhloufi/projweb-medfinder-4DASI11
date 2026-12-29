package com.medfinder.reservation;

import com.medfinder.reservation.exception.ConflictException;
import com.medfinder.reservation.exception.NotFoundException;
import com.medfinder.reservation.exception.RemoteServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Côté patient : réserver, consulter, modifier, annuler. */
class ReservationCrudTest extends AbstractReservationTest {

    private static RemoteServiceException unavailable() {
        return new RemoteServiceException(HttpStatus.SERVICE_UNAVAILABLE, "indisponible", null);
    }

    @Test
    void createReturns201WithCodeAndTotal() throws Exception {
        send(post(URL), patient(), body(2))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(URL + "/")))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.patientUsername").value("patient1"))
                .andExpect(jsonPath("$.pharmacyName").value("Pharmacie Centrale"))
                .andExpect(jsonPath("$.pickupCode").value(startsWith("MF-")))
                .andExpect(jsonPath("$.totalAmount").value(5.0))
                .andExpect(jsonPath("$.lines[0].medicineName").value("Doliprane 1000 mg"));
        verify(rabbitTemplate).convertAndSend(eq("medfinder.events"), eq("reservation.created"), any(Object.class));
    }

    @Test
    void invalidBodyReturns400() throws Exception {
        send(post(URL), patient(), "{\"lines\": []}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.pharmacyId").exists())
                .andExpect(jsonPath("$.errors.lines").exists());
        send(post(URL), patient(), body(0)).andExpect(status().isBadRequest());
    }

    @Test
    void insufficientStockReturns409AndSavesNothing() throws Exception {
        doThrow(new ConflictException("Stock insuffisant", "Il reste 1 unité(s)")).when(stockClient).reserve(any());
        send(post(URL), patient(), body(2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Stock insuffisant"));
        assertEquals(0, orderRepository.count());
    }

    @Test
    void stockServiceDownReturns503AndCompensates() throws Exception {
        doThrow(unavailable()).when(stockClient).reserve(any());
        send(post(URL), patient(), body(2)).andExpect(status().isServiceUnavailable());
        assertEquals(0, orderRepository.count());
        verify(rabbitTemplate).convertAndSend(eq("medfinder.events"), eq("stock.released"), any(Object.class));
    }

    @Test
    void medicineErrorsStopBeforeReservingStock() throws Exception {
        doThrow(new NotFoundException("Médicament introuvable")).when(medicineClient).findById(anyLong());
        send(post(URL), patient(), body(2)).andExpect(status().isNotFound());
        doThrow(unavailable()).when(medicineClient).findById(anyLong());
        send(post(URL), patient(), body(2)).andExpect(status().isServiceUnavailable());
        verify(stockClient, never()).reserve(any());
    }

    @Test
    void pharmacyServiceDownIsDegradedMode() throws Exception {
        doThrow(unavailable()).when(pharmacyClient).findById(anyLong());
        send(post(URL), patient(), body(2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pharmacyName").isEmpty());
    }

    @Test
    void listShowsOnlyMyReservations() throws Exception {
        createReservation();
        mvc.perform(get(URL).with(patient())).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get(URL).param("status", "PENDING").with(patient())).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get(URL).param("status", "READY").with(patient())).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get(URL).with(user("patient2", "PATIENT"))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void updateReplacesLinesAndReleasesOldStock() throws Exception {
        long id = createReservation();
        send(put(URL + "/" + id), patient(), body(3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines", hasSize(1)))
                .andExpect(jsonPath("$.lines[0].quantity").value(3))
                .andExpect(jsonPath("$.totalAmount").value(7.5));
        assertEquals(1, releaseRepository.count());
    }

    @Test
    void cancelKeepsHistoryAndReleasesStock() throws Exception {
        long id = createReservation();
        mvc.perform(delete(URL + "/" + id).with(patient())).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/" + id).with(patient())).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(1, releaseRepository.count());
        mvc.perform(delete(URL + "/" + id).with(patient())).andExpect(status().isConflict());
        assertEquals(1, releaseRepository.count());
    }

    @Test
    void unknownReservationReturns404() throws Exception {
        mvc.perform(get(URL + "/999999").with(patient())).andExpect(status().isNotFound());
    }
}
