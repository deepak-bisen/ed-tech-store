package com.edustore.api.repository;
import com.edustore.api.entity.CouponRedemption; import org.springframework.data.jpa.repository.JpaRepository;
public interface CouponRedemptionRepository extends JpaRepository<CouponRedemption,Long>{ long countByCouponIdAndUserId(Long couponId,Long userId); }
