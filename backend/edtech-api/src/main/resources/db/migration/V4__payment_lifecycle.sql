ALTER TABLE orders
    ADD COLUMN expires_at TIMESTAMP NULL;

ALTER TABLE payments
    ADD COLUMN provider_receipt VARCHAR(100) NULL,
    ADD COLUMN failure_code VARCHAR(100) NULL,
    ADD COLUMN captured_at TIMESTAMP NULL;

CREATE UNIQUE INDEX uq_payments_provider_order
    ON payments(provider, provider_order_id);

CREATE UNIQUE INDEX uq_payments_provider_receipt
    ON payments(provider, provider_receipt);

CREATE UNIQUE INDEX uq_entitlements_order_item_chapter
    ON entitlements(order_item_id, chapter_id);