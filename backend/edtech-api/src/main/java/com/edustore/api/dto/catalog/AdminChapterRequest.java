package com.edustore.api.dto.catalog;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminChapterRequest(
        @NotNull Long subjectId,
        @NotBlank @Size(max = 200) String title,
        @NotNull @Min(1) Integer chapterNumber,
        String description,
        Boolean active
) {
}