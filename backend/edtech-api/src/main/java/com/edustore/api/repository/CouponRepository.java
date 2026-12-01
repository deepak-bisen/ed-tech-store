package com.edustore.api.repository;
import com.edustore.api.entity.Coupon; import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface CouponRepository extends JpaRepository<Coupon,Long>{ Optional<Coupon> findByCodeIgnoreCase(String code); }
