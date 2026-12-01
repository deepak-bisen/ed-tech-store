CREATE TABLE coupons (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 code VARCHAR(100) NOT NULL UNIQUE,
 discount_type VARCHAR(20) NOT NULL,
 discount_value BIGINT NOT NULL,
 valid_from DATETIME NULL,
 valid_until DATETIME NULL,
 max_uses INT NULL,
 max_uses_per_user INT NULL,
 used_count INT NOT NULL DEFAULT 0,
 is_active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE coupon_redemptions (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 coupon_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 order_id BIGINT NOT NULL,
 redeemed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_coupon_redemption_coupon FOREIGN KEY (coupon_id) REFERENCES coupons(id),
 CONSTRAINT fk_coupon_redemption_user FOREIGN KEY (user_id) REFERENCES users(id),
 CONSTRAINT fk_coupon_redemption_order FOREIGN KEY (order_id) REFERENCES orders(id),
 UNIQUE KEY uk_coupon_redemption_order (order_id)
);
