ALTER TABLE events ADD COLUMN event_time TIME AFTER event_date;
ALTER TABLE events ADD COLUMN number_of_groups INT DEFAULT 0 AFTER event_time;

CREATE TABLE event_groups (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    currency VARCHAR(10) DEFAULT 'NGN',
    privacy VARCHAR(20) NOT NULL DEFAULT 'GENERAL',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_event_groups_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
    INDEX idx_event_groups_event_id (event_id)
);

CREATE TABLE event_packages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    image_url VARCHAR(500),
    price DECIMAL(10,2) NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    delivery_type VARCHAR(30) NOT NULL DEFAULT 'PLATFORM',
    package_size VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_event_packages_group FOREIGN KEY (group_id) REFERENCES event_groups(id) ON DELETE CASCADE,
    INDEX idx_event_packages_group_id (group_id)
);

CREATE TABLE payment_setups (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL UNIQUE,
    bank_name VARCHAR(200),
    account_number VARCHAR(20),
    account_name VARCHAR(200),
    payment_deadline_date DATE,
    payment_deadline_time TIME,
    timezone VARCHAR(10) DEFAULT 'WAT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_payment_setups_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);

CREATE TABLE pickup_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL UNIQUE,
    contact_name VARCHAR(200),
    contact_phone VARCHAR(20),
    pickup_location VARCHAR(500),
    state VARCHAR(100),
    city VARCHAR(100),
    pickup_start_date DATE,
    pickup_start_time TIME,
    timezone VARCHAR(10) DEFAULT 'WAT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pickup_details_event FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);
