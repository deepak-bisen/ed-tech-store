package com.edustore.api.service;

import com.edustore.api.dto.checkout.CheckoutRequest;
import com.edustore.api.dto.checkout.CheckoutResponse;
import com.edustore.api.entity.Coupon;
import com.edustore.api.entity.CouponRedemption;
import com.edustore.api.entity.Entitlement;
import com.edustore.api.entity.Order;
import com.edustore.api.entity.OrderItem;
import com.edustore.api.entity.Product;
import com.edustore.api.entity.User;
import com.edustore.api.entity.enums.ProductType;
import com.edustore.api.repository.CouponRedemptionRepository;
import com.edustore.api.repository.CouponRepository;
import com.edustore.api.repository.EntitlementRepository;
import com.edustore.api.repository.OrderItemRepository;
import com.edustore.api.repository.OrderRepository;
import com.edustore.api.repository.ProductRepository;
import com.edustore.api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {
    @Mock private ProductRepository products;
    @Mock private UserRepository users;
    @Mock private OrderRepository orders;
    @Mock private OrderItemRepository items;
    @Mock private EntitlementRepository entitlements;
    @Mock private ProductService productService;
    @Mock private CouponRepository coupons;
    @Mock private CouponRedemptionRepository redemptions;

    private CheckoutService service;
    private User user;
    private Product subjectProduct;

    @BeforeEach
    void setUp() {
        service = new CheckoutService(products, users, orders, items, entitlements,
                productService, coupons, redemptions);

        user = new User();
        user.setId(1L);
        user.setEmail("student@example.test");
        user.setActive(true);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        subjectProduct = new Product();
        subjectProduct.setId(10L);
        subjectProduct.setTitle("Mathematics Subject");
        subjectProduct.setProductType(ProductType.SUBJECT);
        subjectProduct.setPricePaise(11_800L);
        subjectProduct.setActive(true);
    }

    @Test
    void lifetimeChapterPurchaseReceivesUpgradeCredit() {
        stubProduct(subjectProduct, Set.of(100L));
        Entitlement entitlement = entitlement(ProductType.CHAPTER, 2_400L, true);
        when(entitlements.findByUserIdAndChapterIdAndActiveTrue(1L, 100L)).thenReturn(List.of(entitlement));

        CheckoutResponse response = service.createOrder(user.getEmail(), checkoutRequest(null));

        assertEquals(2_400L, response.getDiscountPaise());
        assertEquals(9_400L, response.getTotalPaise());
        org.junit.jupiter.api.Assertions.assertTrue(response.getMessage().contains("Upgrade credit: 2400 paise"));
    }

    @Test
    void upgradeCreditIsCappedAtSubjectPrice() {
        subjectProduct.setPricePaise(2_000L);
        stubProduct(subjectProduct, Set.of(100L, 101L));
        when(entitlements.findByUserIdAndChapterIdAndActiveTrue(1L, 100L))
                .thenReturn(List.of(entitlement(ProductType.CHAPTER, 1_500L, true)));
        when(entitlements.findByUserIdAndChapterIdAndActiveTrue(1L, 101L))
                .thenReturn(List.of(entitlement(ProductType.CHAPTER, 1_000L, true)));

        CheckoutResponse response = service.createOrder(user.getEmail(), checkoutRequest(null));

        assertEquals(2_000L, response.getDiscountPaise());
        assertEquals(0L, response.getTotalPaise());
        org.junit.jupiter.api.Assertions.assertTrue(response.getMessage().contains("Upgrade credit: 2000 paise"));
    }

    @Test
    void entitlementWithoutQualifyingChapterOrderItemGetsNoUpgradeCredit() {
        stubProduct(subjectProduct, Set.of(100L));
        Entitlement freeChapter = entitlement(ProductType.CHAPTER, 2_400L, false);
        when(entitlements.findByUserIdAndChapterIdAndActiveTrue(1L, 100L)).thenReturn(List.of(freeChapter));

        CheckoutResponse response = service.createOrder(user.getEmail(), checkoutRequest(null));

        assertEquals(0L, response.getDiscountPaise());
        assertEquals(11_800L, response.getTotalPaise());
        org.junit.jupiter.api.Assertions.assertTrue(response.getMessage().contains("Upgrade credit: 0 paise"));
    }

    @Test
    void validCouponAppliesDiscountAndPersistsRedemptionAndCheckoutTotals() {
        stubProduct(subjectProduct, Set.of(100L));
        Coupon coupon = coupon("SAVE10", "PERCENT", 10L);
        coupon.setUsedCount(2);
        when(coupons.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CheckoutResponse response = service.createOrder(user.getEmail(), checkoutRequest(" save10 "));

        assertEquals(1_180L, response.getDiscountPaise());
        assertEquals(1_620L, response.getGstPaise());
        assertEquals(10_620L, response.getTotalPaise());
        assertEquals(3, coupon.getUsedCount());

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orders).save(orderCaptor.capture());
        Order savedOrder = orderCaptor.getValue();
        assertEquals(11_800L, savedOrder.getSubtotalPaise());
        assertEquals(1_180L, savedOrder.getDiscountPaise());
        assertEquals(1_620L, savedOrder.getGstPaise());
        assertEquals(10_620L, savedOrder.getTotalPaise());
        assertEquals("SAVE10", savedOrder.getCouponCode());

        ArgumentCaptor<CouponRedemption> redemptionCaptor = ArgumentCaptor.forClass(CouponRedemption.class);
        verify(redemptions).save(redemptionCaptor.capture());
        CouponRedemption redemption = redemptionCaptor.getValue();
        assertSame(coupon, ReflectionTestUtils.getField(redemption, "coupon"));
        assertSame(user, ReflectionTestUtils.getField(redemption, "user"));
        assertSame(savedOrder, ReflectionTestUtils.getField(redemption, "order"));
        verify(coupons).save(coupon);
    }

    @Test
    void unknownCouponIsRejectedWithoutCreatingOrderOrRedemption() {
        stubProduct(subjectProduct, Set.of(100L));
        when(coupons.findByCodeIgnoreCase("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.createOrder(user.getEmail(), checkoutRequest("UNKNOWN")));

        verify(orders, never()).save(any(Order.class));
        verify(redemptions, never()).save(any(CouponRedemption.class));
    }

    @Test
    void inactiveCouponIsRejectedWithoutCreatingOrderOrRedemption() {
        stubProduct(subjectProduct, Set.of(100L));
        Coupon coupon = coupon("SAVE10", "PERCENT", 10L);
        coupon.setActive(false);
        when(coupons.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        assertThrows(IllegalArgumentException.class,
                () -> service.createOrder(user.getEmail(), checkoutRequest("SAVE10")));

        verify(orders, never()).save(any(Order.class));
        verify(redemptions, never()).save(any(CouponRedemption.class));
    }

    @Test
    void expiredCouponIsRejectedWithoutCreatingOrderOrRedemption() {
        stubProduct(subjectProduct, Set.of(100L));
        Coupon coupon = coupon("SAVE10", "PERCENT", 10L);
        coupon.setValidUntil(LocalDateTime.now().minusDays(1));
        when(coupons.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        assertThrows(IllegalArgumentException.class,
                () -> service.createOrder(user.getEmail(), checkoutRequest("SAVE10")));

        verify(orders, never()).save(any(Order.class));
        verify(redemptions, never()).save(any(CouponRedemption.class));
    }

    @Test
    void inclusiveGstAndFinalTotalsAreCalculatedPersistedAndReturned() {
        stubProduct(subjectProduct, Set.of(100L));
        CheckoutResponse response = service.createOrder(user.getEmail(), checkoutRequest(null));

        assertEquals(11_800L, response.getSubtotalPaise());
        assertEquals(0L, response.getDiscountPaise());
        assertEquals(1_800L, response.getGstPaise());
        assertEquals(11_800L, response.getTotalPaise());

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orders).save(orderCaptor.capture());
        Order savedOrder = orderCaptor.getValue();
        assertEquals(11_800L, savedOrder.getSubtotalPaise());
        assertEquals(0L, savedOrder.getDiscountPaise());
        assertEquals(Math.round(savedOrder.getTotalPaise() * (18 / 118.0)), savedOrder.getGstPaise());
        assertEquals(11_800L, savedOrder.getTotalPaise());
    }

    private void stubProduct(Product product, Set<Long> chapterIds) {
        when(products.findById(product.getId())).thenReturn(Optional.of(product));
        when(productService.getProductChapterIds(product.getId())).thenReturn(chapterIds);
    }

    private Entitlement entitlement(ProductType productType, long unitPricePaise, boolean hasOrderItem) {
        Product previousProduct = new Product();
        previousProduct.setProductType(productType);
        Entitlement entitlement = new Entitlement();
        entitlement.setProduct(previousProduct);
        if (hasOrderItem) {
            OrderItem previousItem = new OrderItem();
            previousItem.setUnitPricePaise(unitPricePaise);
            entitlement.setOrderItem(previousItem);
        }
        return entitlement;
    }

    private Coupon coupon(String code, String discountType, long discountValue) {
        Coupon coupon = new Coupon();
        coupon.setId(20L);
        coupon.setCode(code);
        coupon.setDiscountType(discountType);
        coupon.setDiscountValue(discountValue);
        coupon.setActive(true);
        coupon.setUsedCount(0);
        return coupon;
    }

    private CheckoutRequest checkoutRequest(String couponCode) {
        CheckoutRequest request = new CheckoutRequest();
        request.setProductIds(List.of(subjectProduct.getId()));
        request.setCouponCode(couponCode);
        return request;
    }
}