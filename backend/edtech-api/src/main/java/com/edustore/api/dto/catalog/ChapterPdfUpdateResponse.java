package com.edustore.api.dto.catalog;

public record ChapterPdfUpdateResponse(
        Long chapterId,
        String chapterTitle,
        boolean free,
        boolean hasPdf,
        boolean pdfUploaded
) {
}