package com.edustore.api.controller;

import com.edustore.api.dto.catalog.AdminBoardRequest;
import com.edustore.api.dto.catalog.AdminBoardResponse;
import com.edustore.api.dto.catalog.AdminChapterRequest;
import com.edustore.api.dto.catalog.AdminChapterResponse;
import com.edustore.api.dto.catalog.AdminClassRequest;
import com.edustore.api.dto.catalog.AdminClassResponse;
import com.edustore.api.dto.catalog.AdminSubjectRequest;
import com.edustore.api.dto.catalog.AdminSubjectResponse;
import com.edustore.api.service.AdminCatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalog")
public class AdminCatalogController {
    private final AdminCatalogService adminCatalogService;

    public AdminCatalogController(AdminCatalogService adminCatalogService) {
        this.adminCatalogService = adminCatalogService;
    }

    @GetMapping("/boards")
    public List<AdminBoardResponse> getBoards() {
        return adminCatalogService.getBoards();
    }

    @GetMapping("/classes")
    public List<AdminClassResponse> getAllClasses() {
        return adminCatalogService.getAllClasses();
    }

    @PostMapping("/boards")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminBoardResponse createBoard(@Valid @RequestBody AdminBoardRequest request) {
        return adminCatalogService.createBoard(request);
    }

    @PutMapping("/boards/{id}")
    public AdminBoardResponse updateBoard(@PathVariable Long id, @Valid @RequestBody AdminBoardRequest request) {
        return adminCatalogService.updateBoard(id, request);
    }

    @DeleteMapping("/boards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBoard(@PathVariable Long id) {
        adminCatalogService.deleteBoard(id);
    }

    @GetMapping("/boards/{boardId}/classes")
    public List<AdminClassResponse> getClasses(@PathVariable Long boardId) {
        return adminCatalogService.getClasses(boardId);
    }

    @PostMapping("/classes")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminClassResponse createClass(@Valid @RequestBody AdminClassRequest request) {
        return adminCatalogService.createClass(request);
    }

    @PutMapping("/classes/{id}")
    public AdminClassResponse updateClass(@PathVariable Long id, @Valid @RequestBody AdminClassRequest request) {
        return adminCatalogService.updateClass(id, request);
    }

    @DeleteMapping("/classes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClass(@PathVariable Long id) {
        adminCatalogService.deleteClass(id);
    }

    @GetMapping("/classes/{classId}/subjects")
    public List<AdminSubjectResponse> getSubjects(@PathVariable Long classId) {
        return adminCatalogService.getSubjects(classId);
    }

    @GetMapping("/subjects")
    public List<AdminSubjectResponse> getAllSubjects() {
        return adminCatalogService.getAllSubjects();
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminSubjectResponse createSubject(@Valid @RequestBody AdminSubjectRequest request) {
        return adminCatalogService.createSubject(request);
    }

    @PutMapping("/subjects/{id}")
    public AdminSubjectResponse updateSubject(@PathVariable Long id, @Valid @RequestBody AdminSubjectRequest request) {
        return adminCatalogService.updateSubject(id, request);
    }

    @DeleteMapping("/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable Long id) {
        adminCatalogService.deleteSubject(id);
    }

    @GetMapping("/subjects/{subjectId}/chapters")
    public List<AdminChapterResponse> getChapters(@PathVariable Long subjectId) {
        return adminCatalogService.getChapters(subjectId);
    }

    @GetMapping("/chapters")
    public List<AdminChapterResponse> getAllChapters() {
        return adminCatalogService.getAllChapters();
    }

    @PostMapping("/chapters")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminChapterResponse createChapter(@Valid @RequestBody AdminChapterRequest request) {
        return adminCatalogService.createChapter(request);
    }

    @PutMapping("/chapters/{id}")
    public AdminChapterResponse updateChapter(@PathVariable Long id, @Valid @RequestBody AdminChapterRequest request) {
        return adminCatalogService.updateChapter(id, request);
    }

    @DeleteMapping("/chapters/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteChapter(@PathVariable Long id) {
        adminCatalogService.deleteChapter(id);
    }
}