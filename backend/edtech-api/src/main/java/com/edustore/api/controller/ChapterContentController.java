package com.edustore.api.controller;

import com.edustore.api.service.ChapterContentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/chapters")
public class ChapterContentController {
    private final ChapterContentService chapterContentService;

    public ChapterContentController(ChapterContentService chapterContentService) {
        this.chapterContentService = chapterContentService;
    }

    @GetMapping(value = "/{chapterId}/content", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> getChapterContent(@PathVariable Long chapterId, Principal principal) {
        byte[] content = chapterContentService.readChapterContent(chapterId, principal.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"chapter-" + chapterId + ".pdf\"")
                .body(content);
    }
}