package com.edustore.api.entity;

import com.edustore.api.entity.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter @Setter @Entity @Table(name="orders")
public class Order {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private User user;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private OrderStatus status=OrderStatus.CREATED;
    @Column(name="subtotal_paise", nullable=false) private Long subtotalPaise;
    @Column(name="discount_paise", nullable=false) private Long discountPaise=0L;
    @Column(name="gst_paise", nullable=false) private Long gstPaise=0L;
    @Column(name="total_paise", nullable=false) private Long totalPaise;
    @Column(name="coupon_code", length=100) private String couponCode;
    @Column(name="expires_at") private LocalDateTime expiresAt;
    @Column(name="created_at", nullable=false, updatable=false) private LocalDateTime createdAt;
    @Column(name="updated_at", nullable=false) private LocalDateTime updatedAt;
    @PrePersist void onCreate(){ LocalDateTime now=LocalDateTime.now(); createdAt=now; updatedAt=now; }
    @PreUpdate void onUpdate(){ updatedAt=LocalDateTime.now(); }
}
