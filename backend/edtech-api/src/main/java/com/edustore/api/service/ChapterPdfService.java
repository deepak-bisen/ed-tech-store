package com.edustore.api.service;

import com.edustore.api.dto.catalog.ChapterPdfUpdateResponse;
import com.edustore.api.entity.Chapter;
import com.edustore.api.repository.ChapterRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
public class ChapterPdfService {
    private final ChapterRepository chapterRepository;
    private final Path storageDirectory;
    private final long maxFileSizeBytes;

    public ChapterPdfService(
            ChapterRepository chapterRepository,
            @Value("${edustore.chapter-pdf.storage-directory:./uploads/chapters}") String storageDirectory,
            @Value("${edustore.chapter-pdf.max-file-size-bytes:20971520}") long maxFileSizeBytes
    ) {
        this.chapterRepository = chapterRepository;
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    @Transactional
    public ChapterPdfUpdateResponse updateChapter(Long chapterId, MultipartFile file, boolean free) {
        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter not found"));

        boolean pdfUploaded = false;
        if (file != null) {
            byte[] content = validateAndRead(file);
            String generatedFilename = UUID.randomUUID() + ".pdf";
            Path target = storageDirectory.resolve(generatedFilename).normalize();
            if (!target.getParent().equals(storageDirectory)) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store chapter PDF");
            }
            try {
                Files.createDirectories(storageDirectory);
                Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            } catch (IOException exception) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store chapter PDF");
            }
            chapter.setPdfPath(generatedFilename);
            pdfUploaded = true;
        }

        chapter.setFree(free);
        chapterRepository.save(chapter);

        return new ChapterPdfUpdateResponse(
                chapter.getId(),
                chapter.getTitle(),
                Boolean.TRUE.equals(chapter.getFree()),
                chapter.getPdfPath() != null,
                pdfUploaded
        );
    }

    public byte[] readPdf(Chapter chapter) {
        String pdfPath = chapter.getPdfPath();
        if (pdfPath == null || !pdfPath.matches("[0-9a-f-]{36}\\.pdf")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter PDF not found");
        }

        Path target = storageDirectory.resolve(pdfPath).normalize();
        if (!target.startsWith(storageDirectory) || target.equals(storageDirectory)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter PDF not found");
        }

        try {
            Path realStorageDirectory = storageDirectory.toRealPath();
            Path realTarget = target.toRealPath();
            if (!realTarget.startsWith(realStorageDirectory) || !Files.isRegularFile(realTarget)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter PDF not found");
            }
            return Files.readAllBytes(realTarget);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chapter PDF not found");
        }
    }

    private byte[] validateAndRead(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PDF file must not be empty");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "PDF file exceeds the configured size limit");
        }

        try {
            byte[] content = file.getBytes();
            if (content.length == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PDF file must not be empty");
            }
            if (content.length > maxFileSizeBytes) {
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "PDF file exceeds the configured size limit");
            }
            if (!hasPdfSignature(content)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file is not a valid PDF");
            }
            return content;
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read uploaded PDF");
        }
    }

    private boolean hasPdfSignature(byte[] content) {
        if (content.length < 10) {
            return false;
        }
        int headerLength = Math.min(content.length, 1024);
        int trailerStart = Math.max(0, content.length - 1024);
        String header = new String(content, 0, headerLength, StandardCharsets.ISO_8859_1);
        String trailer = new String(content, trailerStart, content.length - trailerStart, StandardCharsets.ISO_8859_1);
        return header.contains("%PDF-") && trailer.contains("%%EOF");
    }
}