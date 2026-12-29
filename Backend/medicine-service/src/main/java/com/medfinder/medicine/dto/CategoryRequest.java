package com.medfinder.medicine.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(

        @NotBlank(message = "name est obligatoire")
        @Size(max = 100, message = "100 caractères au maximum")
        String name
) {
}
