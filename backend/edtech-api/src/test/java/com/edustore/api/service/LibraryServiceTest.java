package com.edustore.api.service;

import com.edustore.api.dto.library.LibraryItemResponse;
import com.edustore.api.entity.Board;
import com.edustore.api.entity.Chapter;
import com.edustore.api.entity.Entitlement;
import com.edustore.api.entity.Product;
import com.edustore.api.entity.SchoolClass;
import com.edustore.api.entity.Subject;
import com.edustore.api.repository.EntitlementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibraryServiceTest {
    @Mock private EntitlementRepository entitlementRepository;

    private LibraryService libraryService;

    @BeforeEach
    void setUp() {
        libraryService = new LibraryService(entitlementRepository);
    }

    @Test
    void libraryIsScopedToAuthenticatedStudentsEmail() {
        Entitlement entitlement = entitlement(null);
        when(entitlementRepository.findActiveLibraryByStudentEmail("student@example.com"))
                .thenReturn(List.of(entitlement));

        List<LibraryItemResponse> library = libraryService.getLibrary("student@example.com");

        assertEquals(1, library.size());
        assertEquals("Algebra", library.getFirst().chapterTitle());
        verify(entitlementRepository).findActiveLibraryByStudentEmail("student@example.com");
    }

    @Test
    void studentWithoutEntitlementsGetsAnEmptyLibrary() {
        when(entitlementRepository.findActiveLibraryByStudentEmail("new@example.com")).thenReturn(List.of());

        assertTrue(libraryService.getLibrary("new@example.com").isEmpty());
    }

    @Test
    void lifetimeEntitlementIsMarkedAsLifetimeAndAccessible() {
        when(entitlementRepository.findActiveLibraryByStudentEmail("student@example.com"))
                .thenReturn(List.of(entitlement(null)));

        LibraryItemResponse item = libraryService.getLibrary("student@example.com").getFirst();

        assertEquals("LIFETIME", item.accessType());
        assertEquals("LIFETIME", item.status());
        assertTrue(item.accessible());
        assertEquals("Mathematics", item.subjectName());
        assertEquals("Class 10", item.className());
        assertEquals("CBSE", item.boardName());
        assertEquals("Chapter", item.productTitle());
        assertNull(item.expiresAt());
    }

    @Test
    void activePassIncludesItsExpiryAndIsAccessible() {
        LocalDateTime expiry = LocalDateTime.now().plusDays(10);
        when(entitlementRepository.findActiveLibraryByStudentEmail("student@example.com"))
                .thenReturn(List.of(entitlement(expiry)));

        LibraryItemResponse item = libraryService.getLibrary("student@example.com").getFirst();

        assertEquals("TIME_LIMITED", item.accessType());
        assertEquals("ACTIVE", item.status());
        assertTrue(item.accessible());
        assertEquals(expiry, item.expiresAt());
    }

    @Test
    void expiredEntitlementIsShownAsExpiredAndNotAccessible() {
        LocalDateTime expiry = LocalDateTime.now().minusDays(1);
        when(entitlementRepository.findActiveLibraryByStudentEmail("student@example.com"))
                .thenReturn(List.of(entitlement(expiry)));

        LibraryItemResponse item = libraryService.getLibrary("student@example.com").getFirst();

        assertEquals("TIME_LIMITED", item.accessType());
        assertEquals("EXPIRED", item.status());
        assertFalse(item.accessible());
        assertEquals(expiry, item.expiresAt());
    }

    private Entitlement entitlement(LocalDateTime expiresAt) {
        Board board = new Board();
        board.setId(1L);
        board.setName("CBSE");

        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setName("Class 10");
        schoolClass.setClassNumber(10);
        schoolClass.setBoard(board);

        Subject subject = new Subject();
        subject.setName("Mathematics");
        subject.setSchoolClass(schoolClass);

        Chapter chapter = new Chapter();
        chapter.setTitle("Algebra");
        chapter.setChapterNumber(1);
        chapter.setSubject(subject);

        Product product = new Product();
        product.setTitle("Chapter");

        Entitlement entitlement = new Entitlement();
        entitlement.setId(1L);
        entitlement.setChapter(chapter);
        entitlement.setProduct(product);
        entitlement.setGrantType("CHAPTER");
        entitlement.setGrantedAt(LocalDateTime.now().minusDays(2));
        entitlement.setExpiresAt(expiresAt);
        entitlement.setActive(true);
        return entitlement;
    }
}