-- EduStore V2: commerce foundation (MySQL 8)
CREATE TABLE orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    subtotal_paise BIGINT NOT NULL,
    discount_paise BIGINT NOT NULL DEFAULT 0,
    gst_paise BIGINT NOT NULL DEFAULT 0,
    total_paise BIGINT NOT NULL,
    coupon_code VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT chk_orders_amounts CHECK (subtotal_paise >= 0 AND discount_paise >= 0 AND gst_paise >= 0 AND total_paise >= 0)
);
CREATE INDEX idx_orders_user_created ON orders(user_id, created_at);

CREATE TABLE order_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_title VARCHAR(200) NOT NULL,
    product_type VARCHAR(30) NOT NULL,
    unit_price_paise BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT chk_order_items_price CHECK (unit_price_paise >= 0),
    CONSTRAINT chk_order_items_quantity CHECK (quantity > 0)
);
CREATE INDEX idx_order_items_order ON order_items(order_id);

CREATE TABLE payments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    provider VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    provider_order_id VARCHAR(150),
    provider_payment_id VARCHAR(150),
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    amount_paise BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    failure_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT chk_payments_amount CHECK (amount_paise >= 0)
);
CREATE INDEX idx_payments_order ON payments(order_id);
CREATE UNIQUE INDEX uq_payments_provider_payment ON payments(provider, provider_payment_id);

CREATE TABLE entitlements (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    chapter_id BIGINT NOT NULL,
    product_id BIGINT,
    order_item_id BIGINT,
    grant_type VARCHAR(30) NOT NULL,
    expires_at TIMESTAMP NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_entitlements_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_entitlements_chapter FOREIGN KEY (chapter_id) REFERENCES chapters(id),
    CONSTRAINT fk_entitlements_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_entitlements_order_item FOREIGN KEY (order_item_id) REFERENCES order_items(id)
);
CREATE INDEX idx_entitlements_user_chapter_active ON entitlements(user_id, chapter_id, is_active);
CREATE INDEX idx_entitlements_expiry ON entitlements(expires_at);

CREATE TABLE webhook_events (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    provider VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    provider_event_id VARCHAR(150),
    event_type VARCHAR(100) NOT NULL,
    payload MEDIUMTEXT NOT NULL,
    processed BOOLEAN NOT NULL DEFAULT FALSE,
    processing_error VARCHAR(1000),
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP NULL,
    CONSTRAINT uq_webhook_provider_event UNIQUE (provider, provider_event_id)
);
