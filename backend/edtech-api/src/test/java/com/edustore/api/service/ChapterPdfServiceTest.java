package com.edustore.api.service;

import com.edustore.api.dto.catalog.ChapterPdfUpdateResponse;
import com.edustore.api.entity.Chapter;
import com.edustore.api.repository.ChapterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChapterPdfServiceTest {
    private static final byte[] VALID_PDF = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes();

    @Mock private ChapterRepository chapterRepository;
    @TempDir Path storageDirectory;

    private Chapter chapter;
    private ChapterPdfService chapterPdfService;

    @BeforeEach
    void setUp() {
        chapter = new Chapter();
        chapter.setTitle("Fractions");
        chapter.setFree(false);
        chapterPdfService = new ChapterPdfService(chapterRepository, storageDirectory.toString(), 1024);
    }

    @Test
    void uploadsValidPdfToGeneratedPathAndUpdatesChapterMetadata() throws Exception {
        when(chapterRepository.findById(12L)).thenReturn(Optional.of(chapter));
        when(chapterRepository.save(any(Chapter.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile file = new MockMultipartFile("file", "student-supplied-name.pdf", "text/plain", VALID_PDF);
        Path previousUpload = storageDirectory.resolve("previous-upload.pdf");
        Files.write(previousUpload, "previous PDF contents".getBytes());
        chapter.setPdfPath(previousUpload.getFileName().toString());

        ChapterPdfUpdateResponse response = chapterPdfService.updateChapter(12L, file, true);

        assertTrue(response.pdfUploaded());
        assertTrue(response.hasPdf());
        assertTrue(response.free());
        assertEquals("Fractions", response.chapterTitle());
        assertTrue(chapter.getPdfPath().matches("[0-9a-f-]{36}\\.pdf"));
        assertArrayEquals(VALID_PDF, Files.readAllBytes(storageDirectory.resolve(chapter.getPdfPath())));
        assertTrue(Files.exists(previousUpload));
        verify(chapterRepository).save(chapter);
    }

    @Test
    void rejectsEmptyFile() {
        when(chapterRepository.findById(12L)).thenReturn(Optional.of(chapter));
        MockMultipartFile file = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterPdfService.updateChapter(12L, file, false));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsContentThatIsNotPdfEvenWhenNameAndMimeTypeClaimPdf() {
        when(chapterRepository.findById(12L)).thenReturn(Optional.of(chapter));
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", "not a pdf document".getBytes());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterPdfService.updateChapter(12L, file, false));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsMissingChapter() {
        when(chapterRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterPdfService.updateChapter(99L, null, true));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updatesFreeAndLockedFlagsWithoutReplacingAnExistingPdf() throws Exception {
        when(chapterRepository.findById(12L)).thenReturn(Optional.of(chapter));
        when(chapterRepository.save(any(Chapter.class))).thenAnswer(invocation -> invocation.getArgument(0));
        chapter.setPdfPath("previous-upload.pdf");

        ChapterPdfUpdateResponse freeResponse = chapterPdfService.updateChapter(12L, null, true);
        ChapterPdfUpdateResponse lockedResponse = chapterPdfService.updateChapter(12L, null, false);

        assertTrue(freeResponse.free());
        assertFalse(lockedResponse.free());
        assertEquals("previous-upload.pdf", chapter.getPdfPath());
        assertFalse(freeResponse.pdfUploaded());
        assertFalse(lockedResponse.pdfUploaded());
    }

    @Test
    void rejectsFilesAboveConfiguredLimit() {
        when(chapterRepository.findById(12L)).thenReturn(Optional.of(chapter));
        MockMultipartFile file = new MockMultipartFile("file", "large.pdf", "application/pdf", new byte[1025]);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> chapterPdfService.updateChapter(12L, file, false));

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, exception.getStatusCode());
    }
}