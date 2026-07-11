ALTER TABLE pending_payments
    ADD COLUMN delivery_address VARCHAR(500) NULL,
    ADD COLUMN delivery_city VARCHAR(100) NULL,
    ADD COLUMN delivery_state VARCHAR(100) NULL,
    ADD COLUMN delivery_phone VARCHAR(20) NULL;
