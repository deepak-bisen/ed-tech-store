package com.edustore.api.dto.library;

import java.time.LocalDateTime;

public record LibraryItemResponse(
        Long entitlementId,
        Long chapterId,
        String chapterTitle,
        Integer chapterNumber,
        Long subjectId,
        String subjectName,
        Long classId,
        String className,
        Integer classNumber,
        Long boardId,
        String boardName,
        String productTitle,
        String grantType,
        String accessType,
        String status,
        boolean accessible,
        LocalDateTime grantedAt,
        LocalDateTime expiresAt
) {
}