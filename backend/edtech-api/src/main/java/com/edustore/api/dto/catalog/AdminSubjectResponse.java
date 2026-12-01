package com.edustore.api.dto.catalog;

public record AdminSubjectResponse(
        Long id,
        String name,
        String code,
        String description,
        Long classId,
        boolean active
) {
}