package com.edustore.api.entity;
import com.edustore.api.entity.enums.PaymentStatus;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter; import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="payments", uniqueConstraints = {
        @UniqueConstraint(name="uq_payments_provider_order", columnNames={"provider", "provider_order_id"}),
        @UniqueConstraint(name="uq_payments_provider_receipt", columnNames={"provider", "provider_receipt"})
})
public class Payment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
 @Column(nullable=false,length=30) private String provider="RAZORPAY";
 @Column(name="provider_order_id",length=150) private String providerOrderId;
 @Column(name="provider_receipt",length=100) private String providerReceipt;
 @Column(name="provider_payment_id",length=150) private String providerPaymentId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private PaymentStatus status=PaymentStatus.CREATED;
 @Column(name="amount_paise",nullable=false) private Long amountPaise;
 @Column(nullable=false,length=10) private String currency="INR";
 @Column(name="signature_verified",nullable=false) private Boolean signatureVerified=false;
 @Column(name="failure_reason",length=500) private String failureReason;
 @Column(name="failure_code",length=100) private String failureCode;
 @Column(name="captured_at") private LocalDateTime capturedAt;
 @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt;
 @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
 @PrePersist void onCreate(){LocalDateTime now=LocalDateTime.now();createdAt=now;updatedAt=now;}
 @PreUpdate void onUpdate(){updatedAt=LocalDateTime.now();}
}
