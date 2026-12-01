package com.edustore.api.service;

import com.edustore.api.dto.catalog.ChapterResponse;
import com.edustore.api.entity.Chapter;
import com.edustore.api.repository.ChapterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChapterService {

    private final ChapterRepository chapterRepository;

    public ChapterService(ChapterRepository chapterRepository) {
        this.chapterRepository = chapterRepository;
    }

    @Transactional(readOnly = true)
    public List<ChapterResponse> getActiveChaptersBySubject(Long subjectId) {

        List<Chapter> chapters =
                chapterRepository.findBySubjectIdAndActiveTrueOrderByChapterNumberAsc(
                        subjectId
                );

        return chapters.stream()
                .map(chapter -> new ChapterResponse(
                        chapter.getId(),
                        chapter.getTitle(),
                        chapter.getChapterNumber(),
                        chapter.getDescription(),
                        Boolean.TRUE.equals(chapter.getFree()),
                        chapter.getSubject().getId()
                ))
                .toList();
    }
}