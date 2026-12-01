package com.edustore.api.service;

import com.edustore.api.dto.library.LibraryItemResponse;
import com.edustore.api.entity.Board;
import com.edustore.api.entity.Chapter;
import com.edustore.api.entity.Entitlement;
import com.edustore.api.entity.SchoolClass;
import com.edustore.api.entity.Subject;
import com.edustore.api.repository.EntitlementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LibraryService {
    private final EntitlementRepository entitlementRepository;

    public LibraryService(EntitlementRepository entitlementRepository) {
        this.entitlementRepository = entitlementRepository;
    }

    @Transactional(readOnly = true)
    public List<LibraryItemResponse> getLibrary(String studentEmail) {
        LocalDateTime now = LocalDateTime.now();
        return entitlementRepository.findActiveLibraryByStudentEmail(studentEmail).stream()
                .map(entitlement -> toResponse(entitlement, now))
                .toList();
    }

    private LibraryItemResponse toResponse(Entitlement entitlement, LocalDateTime now) {
        Chapter chapter = entitlement.getChapter();
        Subject subject = chapter.getSubject();
        SchoolClass schoolClass = subject.getSchoolClass();
        Board board = schoolClass.getBoard();
        LocalDateTime expiresAt = entitlement.getExpiresAt();
        boolean lifetime = expiresAt == null;
        boolean accessible = lifetime || expiresAt.isAfter(now);
        String status = lifetime ? "LIFETIME" : accessible ? "ACTIVE" : "EXPIRED";

        return new LibraryItemResponse(
                entitlement.getId(),
                chapter.getId(),
                chapter.getTitle(),
                chapter.getChapterNumber(),
                subject.getId(),
                subject.getName(),
                schoolClass.getId(),
                schoolClass.getName(),
                schoolClass.getClassNumber(),
                board.getId(),
                board.getName(),
                entitlement.getProduct() == null ? null : entitlement.getProduct().getTitle(),
                entitlement.getGrantType(),
                lifetime ? "LIFETIME" : "TIME_LIMITED",
                status,
                accessible,
                entitlement.getGrantedAt(),
                expiresAt
        );
    }
}