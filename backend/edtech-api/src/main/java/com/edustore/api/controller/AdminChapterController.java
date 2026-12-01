package com.edustore.api.controller;

import com.edustore.api.dto.catalog.ChapterPdfUpdateResponse;
import com.edustore.api.service.ChapterPdfService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/chapters")
public class AdminChapterController {
    private final ChapterPdfService chapterPdfService;

    public AdminChapterController(ChapterPdfService chapterPdfService) {
        this.chapterPdfService = chapterPdfService;
    }

    @PostMapping(value = "/{chapterId}/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ChapterPdfUpdateResponse updateChapterPdf(
            @PathVariable Long chapterId,
            @RequestParam(name = "file", required = false) MultipartFile file,
            @RequestParam(name = "free") boolean free
    ) {
        return chapterPdfService.updateChapter(chapterId, file, free);
    }
}