package com.edustore.api.service;

import com.edustore.api.dto.catalog.AdminBoardRequest;
import com.edustore.api.dto.catalog.AdminChapterRequest;
import com.edustore.api.dto.catalog.AdminClassRequest;
import com.edustore.api.dto.catalog.AdminSubjectRequest;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCatalogServiceTest {
    @Mock private BoardRepository boardRepository;
    @Mock private SchoolClassRepository schoolClassRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private ChapterRepository chapterRepository;
    @Mock private ProductClassRepository productClassRepository;
    @Mock private ProductSubjectRepository productSubjectRepository;
    @Mock private ProductChapterRepository productChapterRepository;
    @Mock private EntitlementRepository entitlementRepository;

    private AdminCatalogService service;

    @BeforeEach
    void setUp() {
        service = new AdminCatalogService(boardRepository, schoolClassRepository, subjectRepository, chapterRepository,
                productClassRepository, productSubjectRepository, productChapterRepository, entitlementRepository);
    }

    @Test
    void createsBoardWithTrimmedRequiredValues() {
        when(boardRepository.save(any(Board.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.createBoard(new AdminBoardRequest("  North Board ", " NB ", "Description", null));

        assertEquals("North Board", response.name());
        assertEquals("NB", response.code());
        assertTrue(response.active());
        verify(boardRepository).save(any(Board.class));
    }

    @Test
    void updatesBoardClassAndSubjectFields() {
        Board board = new Board();
        board.setId(1L);
        when(boardRepository.findById(1L)).thenReturn(Optional.of(board));
        when(boardRepository.save(any(Board.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var boardResponse = service.updateBoard(1L, new AdminBoardRequest("Updated Board", "UB", null, false));
        assertEquals("Updated Board", boardResponse.name());
        assertFalse(boardResponse.active());

        Board parentBoard = new Board();
        parentBoard.setId(10L);
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setBoard(parentBoard);
        when(schoolClassRepository.findById(2L)).thenReturn(Optional.of(schoolClass));
        when(boardRepository.findById(10L)).thenReturn(Optional.of(parentBoard));
        when(schoolClassRepository.save(any(SchoolClass.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var classResponse = service.updateClass(2L, new AdminClassRequest(10L, "Grade 9", 9, true));
        assertEquals("Grade 9", classResponse.name());
        assertEquals(9, classResponse.classNumber());

        SchoolClass parentClass = new SchoolClass();
        ReflectionTestUtils.setField(parentClass, "id", 20L);
        Subject subject = new Subject();
        subject.setSchoolClass(parentClass);
        when(subjectRepository.findById(3L)).thenReturn(Optional.of(subject));
        when(schoolClassRepository.findById(20L)).thenReturn(Optional.of(parentClass));
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var subjectResponse = service.updateSubject(3L, new AdminSubjectRequest(20L, "Science", "SCI", null, true));
        assertEquals("Science", subjectResponse.name());
        assertEquals("SCI", subjectResponse.code());
    }

    @Test
    void classCreationRejectsMissingBoard() {
        when(boardRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.createClass(new AdminClassRequest(99L, "Class 8", 8, true)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void subjectCreationRejectsMissingClass() {
        when(schoolClassRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.createSubject(new AdminSubjectRequest(99L, "Math", "MATH", null, true)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void chapterCreationRejectsMissingSubject() {
        when(subjectRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.createChapter(new AdminChapterRequest(99L, "Fractions", 1, null, true)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void chapterUpdatePreservesExistingPdfAndFreeFlag() {
        Chapter chapter = new Chapter();
        chapter.setTitle("Old title");
        chapter.setPdfPath("existing-upload.pdf");
        chapter.setFree(true);
        Subject subject = new Subject();
        ReflectionTestUtils.setField(subject, "id", 3L);
        chapter.setSubject(subject);
        when(chapterRepository.findById(4L)).thenReturn(Optional.of(chapter));
        when(subjectRepository.findById(3L)).thenReturn(Optional.of(subject));
        when(chapterRepository.findBySubjectIdAndChapterNumber(3L, 2)).thenReturn(Optional.empty());
        when(chapterRepository.save(any(Chapter.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.updateChapter(4L, new AdminChapterRequest(3L, "New title", 2, "Updated", false));

        assertEquals("New title", chapter.getTitle());
        assertEquals("existing-upload.pdf", chapter.getPdfPath());
        assertTrue(chapter.getFree());
        assertFalse(chapter.getActive());
        assertTrue(response.free());
        assertTrue(response.hasPdf());
    }

    @Test
    void boardCannotBeDeletedWhileItHasClasses() {
        when(boardRepository.findById(1L)).thenReturn(Optional.of(new Board()));
        when(schoolClassRepository.existsByBoardId(1L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.deleteBoard(1L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void classCannotBeDeletedWhileProductMapped() {
        when(schoolClassRepository.findById(2L)).thenReturn(Optional.of(new SchoolClass()));
        when(subjectRepository.existsBySchoolClassId(2L)).thenReturn(false);
        when(productClassRepository.existsBySchoolClassId(2L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.deleteClass(2L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void subjectCannotBeDeletedWhileItHasChapters() {
        when(subjectRepository.findById(3L)).thenReturn(Optional.of(new Subject()));
        when(chapterRepository.existsBySubjectId(3L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.deleteSubject(3L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void chapterCannotBeDeletedWhileItHasEntitlements() {
        when(chapterRepository.findById(4L)).thenReturn(Optional.of(new Chapter()));
        when(productChapterRepository.existsByChapterId(4L)).thenReturn(false);
        when(entitlementRepository.existsByChapterId(4L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.deleteChapter(4L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void deletesCatalogueEntitiesWhenTheyHaveNoReferences() {
        Board board = new Board();
        SchoolClass schoolClass = new SchoolClass();
        Subject subject = new Subject();
        Chapter chapter = new Chapter();
        when(boardRepository.findById(1L)).thenReturn(Optional.of(board));
        when(schoolClassRepository.findById(2L)).thenReturn(Optional.of(schoolClass));
        when(subjectRepository.findById(3L)).thenReturn(Optional.of(subject));
        when(chapterRepository.findById(4L)).thenReturn(Optional.of(chapter));

        service.deleteBoard(1L);
        service.deleteClass(2L);
        service.deleteSubject(3L);
        service.deleteChapter(4L);

        verify(boardRepository).delete(board);
        verify(schoolClassRepository).delete(schoolClass);
        verify(subjectRepository).delete(subject);
        verify(chapterRepository).delete(chapter);
    }
}