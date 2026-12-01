package com.edustore.api.entity;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter; import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="coupons")
public class Coupon {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=100) private String code;
 @Column(name="discount_type",nullable=false,length=20) private String discountType;
 @Column(name="discount_value",nullable=false) private Long discountValue;
 @Column(name="valid_from") private LocalDateTime validFrom;
 @Column(name="valid_until") private LocalDateTime validUntil;
 @Column(name="max_uses") private Integer maxUses;
 @Column(name="max_uses_per_user") private Integer maxUsesPerUser;
 @Column(name="used_count",nullable=false) private Integer usedCount=0;
 @Column(name="is_active",nullable=false) private Boolean active=true;
 @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt;
 @PrePersist void create(){createdAt=LocalDateTime.now();}
}
