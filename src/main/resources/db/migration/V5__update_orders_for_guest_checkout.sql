-- V5: Update orders/order_items for guest checkout and Paystack integration
-- Add guest self-identification fields to orders
ALTER TABLE orders ADD COLUMN guest_name VARCHAR(150) AFTER event_id;
ALTER TABLE orders ADD COLUMN guest_phone VARCHAR(20) AFTER guest_name;
ALTER TABLE orders ADD COLUMN guest_email VARCHAR(255) AFTER guest_phone;
ALTER TABLE orders ADD COLUMN host_created BOOLEAN NOT NULL DEFAULT FALSE AFTER paystack_reference;

-- Make guest_id nullable (walk-in guests won't have a pre-registered guest record)
ALTER TABLE orders MODIFY guest_id BIGINT NULL;

-- Update existing orders to populate guest_name from event_guests
UPDATE orders o
    JOIN event_guests eg ON o.guest_id = eg.id
    SET o.guest_name = eg.full_name, o.guest_phone = eg.phone, o.guest_email = eg.email
    WHERE o.guest_name IS NULL;

-- Set guest_name default for any remaining nulls
UPDATE orders SET guest_name = 'Unknown Guest' WHERE guest_name IS NULL;
ALTER TABLE orders MODIFY guest_name VARCHAR(150) NOT NULL;

-- Switch order_items from fabric_product_id to event_package_id
ALTER TABLE order_items DROP FOREIGN KEY fk_order_items_fabric;
ALTER TABLE order_items DROP COLUMN fabric_product_id;
ALTER TABLE order_items ADD COLUMN event_package_id BIGINT NOT NULL AFTER order_id;
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_package FOREIGN KEY (event_package_id) REFERENCES event_packages(id) ON DELETE CASCADE;
ALTER TABLE order_items ADD INDEX idx_order_items_package_id (event_package_id);
