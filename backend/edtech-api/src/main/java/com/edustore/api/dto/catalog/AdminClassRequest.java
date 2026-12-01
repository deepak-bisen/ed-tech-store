package com.edustore.api.dto.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminClassRequest(
        @NotNull Long boardId,
        @NotBlank @Size(max = 50) String name,
        @NotNull @Min(1) @Max(12) Integer classNumber,
        Boolean active
) {
}