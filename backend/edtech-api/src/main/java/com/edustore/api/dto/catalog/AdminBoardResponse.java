package com.edustore.api.dto.catalog;

public record AdminBoardResponse(
        Long id,
        String name,
        String code,
        String description,
        boolean active
) {
}