package com.medfinder.medicine.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Une page de résultats (page commence à 0). */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }
}
