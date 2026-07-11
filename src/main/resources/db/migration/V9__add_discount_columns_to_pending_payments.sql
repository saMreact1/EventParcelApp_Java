ALTER TABLE pending_payments
    ADD COLUMN discount_code VARCHAR(50) NULL,
    ADD COLUMN discount_amount DECIMAL(10,2) NULL;
