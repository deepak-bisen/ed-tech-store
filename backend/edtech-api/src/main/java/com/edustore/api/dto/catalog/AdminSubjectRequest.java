package com.edustore.api.dto.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminSubjectRequest(
        @NotNull Long classId,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50) String code,
        String description,
        Boolean active
) {
}