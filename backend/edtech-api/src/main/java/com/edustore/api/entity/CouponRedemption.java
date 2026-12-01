package com.edustore.api.entity;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="coupon_redemptions")
public class CouponRedemption {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) @JoinColumn(name="coupon_id") private Coupon coupon;
 @ManyToOne(optional=false) @JoinColumn(name="user_id") private User user;
 @ManyToOne(optional=false) @JoinColumn(name="order_id") private Order order;
 @Column(name="redeemed_at",nullable=false) private LocalDateTime redeemedAt=LocalDateTime.now();
 public CouponRedemption(){}
 public CouponRedemption(Coupon coupon,User user,Order order){this.coupon=coupon;this.user=user;this.order=order;}
}
