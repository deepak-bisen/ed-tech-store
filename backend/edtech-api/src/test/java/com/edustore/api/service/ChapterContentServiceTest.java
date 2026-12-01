package com.edustore.api.service;

import com.edustore.api.entity.Chapter;
import com.edustore.api.repository.ChapterRepository;
import com.edustore.api.repository.EntitlementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChapterContentServiceTest {
    private static final Long CHAPTER_ID = 12L;
    private static final String STUDENT_EMAIL = "student@example.com";
    private static final byte[] PDF_CONTENT = "%PDF-1.4\n%%EOF".getBytes();

    @Mock private ChapterRepository chapterRepository;
    @Mock private EntitlementRepository entitlementRepository;
    @TempDir Path storageDirectory;

    private ChapterContentService chapterContentService;
    private ChapterPdfService chapterPdfService;
    private Chapter chapter;

    @BeforeEach
    void setUp() {
        chapterPdfService = new ChapterPdfService(chapterRepository, storageDirectory.toString(), 1024);
        chapterContentService = new ChapterContentService(chapterRepository, entitlementRepository, chapterPdfService);
        chapter = new Chapter();
        chapter.setFree(false);
        chapter.setPdfPath(writePdf());
        lenient().when(chapterRepository.findById(CHAPTER_ID)).thenReturn(Optional.of(chapter));
    }

    @Test
    void freeChapterCanBeReadWithoutAnEntitlement() {
        chapter.setFree(true);

        byte[] content = chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL);

        assertArrayEquals(PDF_CONTENT, content);
        verify(entitlementRepository, never()).findActiveEntitlementExpiryTimes(STUDENT_EMAIL, CHAPTER_ID);
    }

    @Test
    void purchasedChapterCanBeReadWithAnUnexpiredEntitlement() {
        when(entitlementRepository.findActiveEntitlementExpiryTimes(STUDENT_EMAIL, CHAPTER_ID))
                .thenReturn(List.of(LocalDateTime.now().plusDays(1)));

        assertArrayEquals(PDF_CONTENT, chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL));
    }

    @Test
    void lifetimeEntitlementCanReadLockedChapter() {
        when(entitlementRepository.findActiveEntitlementExpiryTimes(STUDENT_EMAIL, CHAPTER_ID))
                .thenReturn(java.util.Collections.singletonList(null));

        assertArrayEquals(PDF_CONTENT, chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL));
    }

    @Test
    void lockedChapterWithoutEntitlementIsForbiddenAndOwnershipIsEmailScoped() {
        when(entitlementRepository.findActiveEntitlementExpiryTimes(STUDENT_EMAIL, CHAPTER_ID)).thenReturn(List.of());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(entitlementRepository).findActiveEntitlementExpiryTimes(STUDENT_EMAIL, CHAPTER_ID);
    }

    @Test
    void entitlementLookupUsesOnlyTheAuthenticatedStudentsEmail() {
        when(entitlementRepository.findActiveEntitlementExpiryTimes(anyString(), eq(CHAPTER_ID)))
                .thenAnswer(invocation -> "another-student@example.com".equals(invocation.getArgument(0))
                        ? List.of(LocalDateTime.now().plusDays(1)) : List.of());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(entitlementRepository).findActiveEntitlementExpiryTimes(STUDENT_EMAIL, CHAPTER_ID);
        verify(entitlementRepository, never()).findActiveEntitlementExpiryTimes("another-student@example.com", CHAPTER_ID);
    }

    @Test
    void expiredPassDoesNotGrantAccess() {
        when(entitlementRepository.findActiveEntitlementExpiryTimes(STUDENT_EMAIL, CHAPTER_ID))
                .thenReturn(List.of(LocalDateTime.now().minusSeconds(1)));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void missingChapterReturnsNotFound() {
        when(chapterRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterContentService.readChapterContent(99L, STUDENT_EMAIL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void missingPdfReturnsNotFoundForAnAuthorizedFreeChapter() {
        chapter.setFree(true);
        chapter.setPdfPath(null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void pdfMetadataCannotEscapeConfiguredStorageDirectory() {
        chapter.setFree(true);
        chapter.setPdfPath("..\\private.pdf");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterContentService.readChapterContent(CHAPTER_ID, STUDENT_EMAIL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private String writePdf() {
        String filename = UUID.randomUUID() + ".pdf";
        try {
            Files.write(storageDirectory.resolve(filename), PDF_CONTENT);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
        return filename;
    }
}