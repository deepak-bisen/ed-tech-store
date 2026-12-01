package com.edustore.api.service;

import com.edustore.api.entity.Chapter;
import com.edustore.api.repository.ChapterRepository;
import com.edustore.api.repository.EntitlementRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class ChapterContentService {
    private final ChapterRepository chapterRepository;
    private final EntitlementRepository entitlementRepository;
    private final ChapterPdfService chapterPdfService;

    public ChapterContentService(
            ChapterRepository chapterRepository,
            EntitlementRepository entitlementRepository,
            ChapterPdfService chapterPdfService
    ) {
        this.chapterRepository = chapterRepository;
        this.entitlementRepository = entitlementRepository;
        this.chapterPdfService = chapterPdfService;
    }

    @Transactional(readOnly = true)
    public byte[] readChapterContent(Long chapterId, String studentEmail) {
        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter not found"));

        if (!Boolean.TRUE.equals(chapter.getFree()) && !hasCurrentEntitlement(chapterId, studentEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chapter access is not included in your library");
        }

        return chapterPdfService.readPdf(chapter);
    }

    private boolean hasCurrentEntitlement(Long chapterId, String studentEmail) {
        LocalDateTime now = LocalDateTime.now();
        return entitlementRepository.findActiveEntitlementExpiryTimes(studentEmail, chapterId).stream()
                .anyMatch(expiresAt -> expiresAt == null || expiresAt.isAfter(now));
    }
}