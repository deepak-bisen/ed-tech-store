package com.edustore.api.dto.catalog;

public record AdminChapterResponse(
        Long id,
        String title,
        Integer chapterNumber,
        String description,
        Long subjectId,
        boolean free,
        boolean active,
        boolean hasPdf
) {
}