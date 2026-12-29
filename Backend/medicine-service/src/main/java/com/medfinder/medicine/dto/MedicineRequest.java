package com.medfinder.medicine.dto;

import com.medfinder.medicine.entity.MedicineForm;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Corps de POST et PUT. */
public record MedicineRequest(

        @NotBlank(message = "name est obligatoire")
        @Size(max = 150, message = "150 caractères au maximum")
        String name,

        @NotBlank(message = "activeIngredient est obligatoire")
        @Size(max = 150, message = "150 caractères au maximum")
        String activeIngredient,

        @NotBlank(message = "dosage est obligatoire")
        @Size(max = 50, message = "50 caractères au maximum")
        String dosage,

        @NotNull(message = "form est obligatoire")
        MedicineForm form,

        @NotBlank(message = "manufacturer est obligatoire")
        @Size(max = 100, message = "100 caractères au maximum")
        String manufacturer,

        @NotNull(message = "price est obligatoire")
        @Positive(message = "price doit être positif")
        @Digits(integer = 7, fraction = 3, message = "3 décimales au maximum")
        BigDecimal price,

        @NotNull(message = "prescriptionRequired est obligatoire")
        Boolean prescriptionRequired,

        @NotNull(message = "categoryId est obligatoire")
        Long categoryId
) {
}
