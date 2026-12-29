package com.medfinder.medicine.dto;

import com.medfinder.medicine.entity.Medicine;
import com.medfinder.medicine.entity.MedicineForm;

import java.math.BigDecimal;

/** MS3 et MS4 lisent id et name : ne pas renommer ces deux champs. */
public record MedicineResponse(
        Long id,
        String name,
        String activeIngredient,
        String dosage,
        MedicineForm form,
        String manufacturer,
        BigDecimal price,
        boolean prescriptionRequired,
        CategoryResponse category
) {

    public static MedicineResponse from(Medicine m) {
        return new MedicineResponse(m.getId(), m.getName(), m.getActiveIngredient(), m.getDosage(), m.getForm(),
                m.getManufacturer(), m.getPrice(), m.isPrescriptionRequired(), CategoryResponse.from(m.getCategory()));
    }
}
