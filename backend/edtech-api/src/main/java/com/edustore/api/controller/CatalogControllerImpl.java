package com.edustore.api.controller;

import com.edustore.api.dto.catalog.BoardResponse;
import com.edustore.api.dto.catalog.ChapterResponse;
import com.edustore.api.dto.catalog.ClassResponse;
import com.edustore.api.dto.catalog.SubjectResponse;
import com.edustore.api.service.BoardService;
import com.edustore.api.service.ChapterService;
import com.edustore.api.service.ClassService;
import com.edustore.api.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogControllerImpl {

    private final BoardService boardService;
    private final ClassService classService;
    private final SubjectService subjectService;
    private final ChapterService chapterService;

    @Autowired
    public CatalogControllerImpl(BoardService boardService, ClassService classService,  SubjectService subjectService, ChapterService chapterService) {
        this.boardService = boardService;
        this.classService = classService;
        this.subjectService = subjectService;
        this.chapterService = chapterService;
    }

    // Get all active boards
    @GetMapping("/boards")
    public List<BoardResponse> getBoards() {
        return boardService.getActiveBoards();
    }

    // Get all active classes for a board
    @GetMapping("/boards/{boardId}/classes")
    public List<ClassResponse> getClassesByBoard(@PathVariable Long boardId) {
        return classService.getActiveClassesByBoard(boardId);
    }

    // Get all active subjects for a class
    @GetMapping("/classes/{classId}/subjects")
    public List<SubjectResponse> getSubjectsByClass(
            @PathVariable Long classId) {
        return subjectService.getActiveSubjectsByClass(classId);
    }

    // Get all active chapters for a subject
    @GetMapping("/subjects/{subjectId}/chapters")
    public List<ChapterResponse> getChaptersBySubject(
            @PathVariable Long subjectId) {
        return chapterService.getActiveChaptersBySubject(subjectId);
    }
}