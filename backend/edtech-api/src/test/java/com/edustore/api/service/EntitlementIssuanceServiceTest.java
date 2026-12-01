package com.edustore.api.service;

import com.edustore.api.entity.Chapter;
import com.edustore.api.entity.Entitlement;
import com.edustore.api.entity.Order;
import com.edustore.api.entity.OrderItem;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.Product;
import com.edustore.api.entity.User;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.entity.enums.ProductType;
import com.edustore.api.repository.ChapterRepository;
import com.edustore.api.repository.EntitlementRepository;
import com.edustore.api.repository.OrderItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntitlementIssuanceServiceTest {
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private EntitlementRepository entitlementRepository;
    @Mock private ChapterRepository chapterRepository;
    @Mock private ProductService productService;

    private EntitlementIssuanceService service;
    private Payment payment;
    private OrderItem item;
    private Chapter firstChapter;
    private Chapter secondChapter;
    private LocalDateTime capturedAt;

    @BeforeEach
    void setUp() {
        service = new EntitlementIssuanceService(
                orderItemRepository, entitlementRepository, chapterRepository, productService
        );
        User user = new User();
        user.setId(1L);
        user.setEmail("student@example.com");
        Order order = new Order();
        order.setId(2L);
        order.setUser(user);
        payment = new Payment();
        payment.setId(3L);
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.CAPTURED);

        Product product = new Product();
        product.setId(4L);
        item = new OrderItem();
        item.setId(5L);
        item.setOrder(order);
        item.setProduct(product);
        item.setProductType(ProductType.MONTHLY_PASS);

        firstChapter = org.mockito.Mockito.mock(Chapter.class);
        secondChapter = org.mockito.Mockito.mock(Chapter.class);
        capturedAt = LocalDateTime.of(2026, 3, 5, 9, 30);
    }

    @Test
    void monthlyPassGrantsEveryExpandedChapterUntilThirtyDaysAfterCapture() {
        stubExpandedChapters();
        when(entitlementRepository.findByOrderItemId(5L)).thenReturn(List.of());
        service.issueForCapturedPayment(payment, capturedAt);

        List<Entitlement> grants = savedEntitlements();
        assertEquals(2, grants.size());
        for (Entitlement grant : grants) {
            assertEquals(capturedAt, grant.getGrantedAt());
            assertEquals(capturedAt.plusDays(30), grant.getExpiresAt());
            assertEquals(payment.getOrder().getUser(), grant.getUser());
            assertEquals(item, grant.getOrderItem());
            assertEquals(item.getProduct(), grant.getProduct());
            assertEquals("MONTHLY_PASS", grant.getGrantType());
        }
    }

    @Test
    void annualPassExpiresAfterThreeHundredSixtyFiveDaysAndLifetimeProductsNeverExpire() {
        stubExpandedChapters();
        when(entitlementRepository.findByOrderItemId(5L)).thenReturn(List.of());
        item.setProductType(ProductType.ANNUAL_PASS);
        service.issueForCapturedPayment(payment, capturedAt);
        assertEquals(capturedAt.plusDays(365), savedEntitlements().getFirst().getExpiresAt());

        org.mockito.Mockito.reset(entitlementRepository);
        item.setProductType(ProductType.SUBJECT);
        when(entitlementRepository.findByOrderItemId(5L)).thenReturn(List.of());

        service.issueForCapturedPayment(payment, capturedAt);

        assertNull(savedEntitlements().getFirst().getExpiresAt());
    }

    @Test
    void bundleAndChapterGrantsAreLifetimeEntitlements() {
        stubExpandedChapters();
        when(entitlementRepository.findByOrderItemId(5L)).thenReturn(List.of());
        item.setProductType(ProductType.BUNDLE);

        service.issueForCapturedPayment(payment, capturedAt);

        List<Entitlement> grants = savedEntitlements();
        assertEquals(2, grants.size());
        grants.forEach(grant -> assertNull(grant.getExpiresAt()));
    }

    @Test
    void repeatedIssuanceSkipsChaptersAlreadyGrantedForTheSameOrderItem() {
        when(orderItemRepository.findByOrderId(2L)).thenReturn(List.of(item));
        when(productService.getProductChapterIds(4L)).thenReturn(new LinkedHashSet<>(List.of(10L, 11L)));
        when(firstChapter.getId()).thenReturn(10L);
        Entitlement existing = new Entitlement();
        existing.setChapter(firstChapter);
        when(entitlementRepository.findByOrderItemId(5L)).thenReturn(List.of(existing));
        when(chapterRepository.findById(11L)).thenReturn(Optional.of(secondChapter));

        service.issueForCapturedPayment(payment, capturedAt);

        verify(entitlementRepository, times(1)).save(any(Entitlement.class));
        verify(chapterRepository, never()).findById(10L);
    }

    @Test
    void refusesToIssueForAnUncapturedPayment() {
        payment.setStatus(PaymentStatus.PENDING);

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> service.issueForCapturedPayment(payment, capturedAt));

        verify(entitlementRepository, never()).save(any(Entitlement.class));
    }

    private List<Entitlement> savedEntitlements() {
        ArgumentCaptor<Entitlement> captor = ArgumentCaptor.forClass(Entitlement.class);
        verify(entitlementRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getAllValues();
    }

    private void stubExpandedChapters() {
        when(orderItemRepository.findByOrderId(2L)).thenReturn(List.of(item));
        when(productService.getProductChapterIds(4L)).thenReturn(new LinkedHashSet<>(List.of(10L, 11L)));
        when(chapterRepository.findById(10L)).thenReturn(Optional.of(firstChapter));
        when(chapterRepository.findById(11L)).thenReturn(Optional.of(secondChapter));
    }
}