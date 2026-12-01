package com.edustore.api.service;

import com.edustore.api.dto.catalog.AdminBoardRequest;
import com.edustore.api.dto.catalog.AdminBoardResponse;
import com.edustore.api.dto.catalog.AdminChapterRequest;
import com.edustore.api.dto.catalog.AdminChapterResponse;
import com.edustore.api.dto.catalog.AdminClassRequest;
import com.edustore.api.dto.catalog.AdminClassResponse;
import com.edustore.api.dto.catalog.AdminSubjectRequest;
import com.edustore.api.dto.catalog.AdminSubjectResponse;
import com.edustore.api.entity.Board;
import com.edustore.api.entity.Chapter;
import com.edustore.api.entity.SchoolClass;
import com.edustore.api.entity.Subject;
import com.edustore.api.repository.BoardRepository;
import com.edustore.api.repository.ChapterRepository;
import com.edustore.api.repository.EntitlementRepository;
import com.edustore.api.repository.ProductChapterRepository;
import com.edustore.api.repository.ProductClassRepository;
import com.edustore.api.repository.ProductSubjectRepository;
import com.edustore.api.repository.SchoolClassRepository;
import com.edustore.api.repository.SubjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class AdminCatalogService {
    private final BoardRepository boardRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final ProductClassRepository productClassRepository;
    private final ProductSubjectRepository productSubjectRepository;
    private final ProductChapterRepository productChapterRepository;
    private final EntitlementRepository entitlementRepository;

    public AdminCatalogService(
            BoardRepository boardRepository,
            SchoolClassRepository schoolClassRepository,
            SubjectRepository subjectRepository,
            ChapterRepository chapterRepository,
            ProductClassRepository productClassRepository,
            ProductSubjectRepository productSubjectRepository,
            ProductChapterRepository productChapterRepository,
            EntitlementRepository entitlementRepository
    ) {
        this.boardRepository = boardRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.subjectRepository = subjectRepository;
        this.chapterRepository = chapterRepository;
        this.productClassRepository = productClassRepository;
        this.productSubjectRepository = productSubjectRepository;
        this.productChapterRepository = productChapterRepository;
        this.entitlementRepository = entitlementRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminBoardResponse> getBoards() {
        return boardRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminClassResponse> getAllClasses() {
        return schoolClassRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminBoardResponse createBoard(AdminBoardRequest request) {
        ensureBoardNamesAvailable(request.name(), request.code(), null);
        Board board = new Board();
        apply(board, request);
        return toResponse(boardRepository.save(board));
    }

    @Transactional
    public AdminBoardResponse updateBoard(Long id, AdminBoardRequest request) {
        Board board = requireBoard(id);
        ensureBoardNamesAvailable(request.name(), request.code(), id);
        apply(board, request);
        return toResponse(boardRepository.save(board));
    }

    @Transactional
    public void deleteBoard(Long id) {
        Board board = requireBoard(id);
        if (schoolClassRepository.existsByBoardId(id)) {
            throw conflict("Cannot delete a board that still has classes");
        }
        boardRepository.delete(board);
    }

    @Transactional(readOnly = true)
    public List<AdminClassResponse> getClasses(Long boardId) {
        requireBoard(boardId);
        return schoolClassRepository.findByBoardId(boardId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminClassResponse createClass(AdminClassRequest request) {
        Board board = requireBoard(request.boardId());
        ensureClassNumberAvailable(board.getId(), request.classNumber(), null);
        SchoolClass schoolClass = new SchoolClass();
        apply(schoolClass, request, board);
        return toResponse(schoolClassRepository.save(schoolClass));
    }

    @Transactional
    public AdminClassResponse updateClass(Long id, AdminClassRequest request) {
        SchoolClass schoolClass = requireClass(id);
        Board board = requireBoard(request.boardId());
        ensureClassNumberAvailable(board.getId(), request.classNumber(), id);
        apply(schoolClass, request, board);
        return toResponse(schoolClassRepository.save(schoolClass));
    }

    @Transactional
    public void deleteClass(Long id) {
        SchoolClass schoolClass = requireClass(id);
        if (subjectRepository.existsBySchoolClassId(id) || productClassRepository.existsBySchoolClassId(id)) {
            throw conflict("Cannot delete a class referenced by subjects or products");
        }
        schoolClassRepository.delete(schoolClass);
    }

    @Transactional(readOnly = true)
    public List<AdminSubjectResponse> getSubjects(Long classId) {
        requireClass(classId);
        return subjectRepository.findBySchoolClassId(classId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminSubjectResponse> getAllSubjects() {
        return subjectRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminSubjectResponse createSubject(AdminSubjectRequest request) {
        SchoolClass schoolClass = requireClass(request.classId());
        ensureSubjectCodeAvailable(schoolClass.getId(), request.code(), null);
        Subject subject = new Subject();
        apply(subject, request, schoolClass);
        return toResponse(subjectRepository.save(subject));
    }

    @Transactional
    public AdminSubjectResponse updateSubject(Long id, AdminSubjectRequest request) {
        Subject subject = requireSubject(id);
        SchoolClass schoolClass = requireClass(request.classId());
        ensureSubjectCodeAvailable(schoolClass.getId(), request.code(), id);
        apply(subject, request, schoolClass);
        return toResponse(subjectRepository.save(subject));
    }

    @Transactional
    public void deleteSubject(Long id) {
        Subject subject = requireSubject(id);
        if (chapterRepository.existsBySubjectId(id) || productSubjectRepository.existsBySubjectId(id)) {
            throw conflict("Cannot delete a subject referenced by chapters or products");
        }
        subjectRepository.delete(subject);
    }

    @Transactional(readOnly = true)
    public List<AdminChapterResponse> getChapters(Long subjectId) {
        requireSubject(subjectId);
        return chapterRepository.findBySubjectIdOrderByChapterNumberAsc(subjectId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminChapterResponse> getAllChapters() {
        return chapterRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminChapterResponse createChapter(AdminChapterRequest request) {
        Subject subject = requireSubject(request.subjectId());
        ensureChapterNumberAvailable(subject.getId(), request.chapterNumber(), null);
        Chapter chapter = new Chapter();
        apply(chapter, request, subject);
        return toResponse(chapterRepository.save(chapter));
    }

    @Transactional
    public AdminChapterResponse updateChapter(Long id, AdminChapterRequest request) {
        Chapter chapter = requireChapter(id);
        Subject subject = requireSubject(request.subjectId());
        ensureChapterNumberAvailable(subject.getId(), request.chapterNumber(), id);
        apply(chapter, request, subject);
        return toResponse(chapterRepository.save(chapter));
    }

    @Transactional
    public void deleteChapter(Long id) {
        Chapter chapter = requireChapter(id);
        if (productChapterRepository.existsByChapterId(id) || entitlementRepository.existsByChapterId(id)) {
            throw conflict("Cannot delete a chapter referenced by products or student entitlements");
        }
        chapterRepository.delete(chapter);
    }

    private void ensureBoardNamesAvailable(String name, String code, Long currentId) {
        String normalizedName = name.trim();
        String normalizedCode = code.trim();
        boardRepository.findByNameIgnoreCase(normalizedName).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), currentId)) {
                throw conflict("A board with this name already exists");
            }
        });
        boardRepository.findByCodeIgnoreCase(normalizedCode).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), currentId)) {
                throw conflict("A board with this code already exists");
            }
        });
    }

    private void ensureClassNumberAvailable(Long boardId, Integer number, Long currentId) {
        schoolClassRepository.findByBoardIdAndClassNumber(boardId, number).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), currentId)) {
                throw conflict("This board already has a class with that number");
            }
        });
    }

    private void ensureSubjectCodeAvailable(Long classId, String code, Long currentId) {
        subjectRepository.findBySchoolClassIdAndCodeIgnoreCase(classId, code.trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), currentId)) {
                throw conflict("This class already has a subject with that code");
            }
        });
    }

    private void ensureChapterNumberAvailable(Long subjectId, Integer number, Long currentId) {
        chapterRepository.findBySubjectIdAndChapterNumber(subjectId, number).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), currentId)) {
                throw conflict("This subject already has a chapter with that number");
            }
        });
    }

    private void apply(Board board, AdminBoardRequest request) {
        board.setName(request.name().trim());
        board.setCode(request.code().trim());
        board.setDescription(request.description());
        if (request.active() != null) {
            board.setActive(request.active());
        }
    }

    private void apply(SchoolClass schoolClass, AdminClassRequest request, Board board) {
        schoolClass.setBoard(board);
        schoolClass.setName(request.name().trim());
        schoolClass.setClassNumber(request.classNumber());
        if (request.active() != null) {
            schoolClass.setActive(request.active());
        }
    }

    private void apply(Subject subject, AdminSubjectRequest request, SchoolClass schoolClass) {
        subject.setSchoolClass(schoolClass);
        subject.setName(request.name().trim());
        subject.setCode(request.code().trim());
        subject.setDescription(request.description());
        if (request.active() != null) {
            subject.setActive(request.active());
        }
    }

    private void apply(Chapter chapter, AdminChapterRequest request, Subject subject) {
        chapter.setSubject(subject);
        chapter.setTitle(request.title().trim());
        chapter.setChapterNumber(request.chapterNumber());
        chapter.setDescription(request.description());
        if (request.active() != null) {
            chapter.setActive(request.active());
        }
    }

    private Board requireBoard(Long id) {
        return boardRepository.findById(id)
                .orElseThrow(() -> notFound("Board not found"));
    }

    private SchoolClass requireClass(Long id) {
        return schoolClassRepository.findById(id)
                .orElseThrow(() -> notFound("Class not found"));
    }

    private Subject requireSubject(Long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> notFound("Subject not found"));
    }

    private Chapter requireChapter(Long id) {
        return chapterRepository.findById(id)
                .orElseThrow(() -> notFound("Chapter not found"));
    }

    private AdminBoardResponse toResponse(Board board) {
        return new AdminBoardResponse(board.getId(), board.getName(), board.getCode(), board.getDescription(),
                Boolean.TRUE.equals(board.getActive()));
    }

    private AdminClassResponse toResponse(SchoolClass schoolClass) {
        return new AdminClassResponse(schoolClass.getId(), schoolClass.getName(), schoolClass.getClassNumber(),
                schoolClass.getBoard().getId(), Boolean.TRUE.equals(schoolClass.getActive()));
    }

    private AdminSubjectResponse toResponse(Subject subject) {
        return new AdminSubjectResponse(subject.getId(), subject.getName(), subject.getCode(), subject.getDescription(),
                subject.getSchoolClass().getId(), Boolean.TRUE.equals(subject.getActive()));
    }

    private AdminChapterResponse toResponse(Chapter chapter) {
        return new AdminChapterResponse(chapter.getId(), chapter.getTitle(), chapter.getChapterNumber(),
                chapter.getDescription(), chapter.getSubject().getId(), Boolean.TRUE.equals(chapter.getFree()),
                Boolean.TRUE.equals(chapter.getActive()), chapter.getPdfPath() != null && !chapter.getPdfPath().isBlank());
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}