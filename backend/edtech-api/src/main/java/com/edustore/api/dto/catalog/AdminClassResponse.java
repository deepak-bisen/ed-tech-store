package com.edustore.api.dto.catalog;

public record AdminClassResponse(
        Long id,
        String name,
        Integer classNumber,
        Long boardId,
        boolean active
) {
}