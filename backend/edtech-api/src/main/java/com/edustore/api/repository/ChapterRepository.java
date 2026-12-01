package com.edustore.api.repository;

import com.edustore.api.entity.Chapter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChapterRepository extends JpaRepository<Chapter, Long> {
    List<Chapter> findBySubjectIdOrderByChapterNumberAsc(Long subjectId);

    List<Chapter> findBySubjectIdAndActiveTrueOrderByChapterNumberAsc(
            Long subjectId
    );

    List<Chapter> findBySubjectIdAndFreeTrueAndActiveTrueOrderByChapterNumberAsc(
            Long subjectId
    );

    Optional<Chapter> findBySubjectIdAndChapterNumber(
            Long subjectId,
            Integer chapterNumber
    );

    boolean existsBySubjectIdAndChapterNumber(
            Long subjectId,
            Integer chapterNumber
    );

    boolean existsBySubjectId(Long subjectId);
}
