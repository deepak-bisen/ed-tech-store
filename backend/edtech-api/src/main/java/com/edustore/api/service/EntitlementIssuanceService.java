package com.edustore.api.service;

import com.edustore.api.entity.Chapter;
import com.edustore.api.entity.Entitlement;
import com.edustore.api.entity.OrderItem;
import com.edustore.api.entity.Payment;
import com.edustore.api.entity.enums.PaymentStatus;
import com.edustore.api.entity.enums.ProductType;
import com.edustore.api.repository.ChapterRepository;
import com.edustore.api.repository.EntitlementRepository;
import com.edustore.api.repository.OrderItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

@Service
public class EntitlementIssuanceService {
    private final OrderItemRepository orderItemRepository;
    private final EntitlementRepository entitlementRepository;
    private final ChapterRepository chapterRepository;
    private final ProductService productService;

    public EntitlementIssuanceService(
            OrderItemRepository orderItemRepository,
            EntitlementRepository entitlementRepository,
            ChapterRepository chapterRepository,
            ProductService productService
    ) {
        this.orderItemRepository = orderItemRepository;
        this.entitlementRepository = entitlementRepository;
        this.chapterRepository = chapterRepository;
        this.productService = productService;
    }

    @Transactional
    public void issueForCapturedPayment(Payment payment, LocalDateTime capturedAt) {
        if (payment.getStatus() != PaymentStatus.CAPTURED && payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Entitlements can only be issued for captured payments");
        }
        if (capturedAt == null) {
            throw new IllegalArgumentException("Payment capture time is required");
        }

        List<OrderItem> items = orderItemRepository.findByOrderId(payment.getOrder().getId());
        if (items.isEmpty()) {
            throw new IllegalStateException("Captured order has no order items");
        }
        for (OrderItem item : items) {
            Set<Long> chapterIds = productService.getProductChapterIds(item.getProduct().getId());
            if (chapterIds.isEmpty()) {
                throw new IllegalStateException("Purchased product has no chapter content");
            }

            Set<Long> alreadyGranted = new HashSet<>();
            entitlementRepository.findByOrderItemId(item.getId())
                    .forEach(entitlement -> alreadyGranted.add(entitlement.getChapter().getId()));
            LocalDateTime expiresAt = expiryFor(item.getProductType(), capturedAt);

            for (Long chapterId : chapterIds) {
                if (alreadyGranted.contains(chapterId)) {
                    continue;
                }
                Chapter chapter = chapterRepository.findById(chapterId)
                        .orElseThrow(() -> new IllegalStateException("Purchased chapter no longer exists"));
                Entitlement entitlement = new Entitlement();
                entitlement.setUser(payment.getOrder().getUser());
                entitlement.setChapter(chapter);
                entitlement.setProduct(item.getProduct());
                entitlement.setOrderItem(item);
                entitlement.setGrantType(item.getProductType().name());
                entitlement.setExpiresAt(expiresAt);
                entitlement.setActive(true);
                entitlement.setGrantedAt(capturedAt);
                entitlementRepository.save(entitlement);
            }
        }
    }

    private LocalDateTime expiryFor(ProductType productType, LocalDateTime capturedAt) {
        if (productType == ProductType.MONTHLY_PASS) {
            return capturedAt.plusDays(30);
        }
        if (productType == ProductType.ANNUAL_PASS) {
            return capturedAt.plusDays(365);
        }
        return null;
    }
}