CREATE TABLE restaurant_table (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    capacity TINYINT UNSIGNED NOT NULL,
    zone VARCHAR(40) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    unique_code VARCHAR(20) GENERATED ALWAYS AS (IF(active, code, NULL)) STORED,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_restaurant_table_unique_code (unique_code),
    KEY idx_restaurant_table_zone (zone),
    CONSTRAINT chk_restaurant_table_capacity CHECK (capacity BETWEEN 1 AND 20),
    CONSTRAINT chk_restaurant_table_status CHECK (status IN ('AVAILABLE', 'OUT_OF_SERVICE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE customer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NULL,
    phone VARCHAR(30) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_customer_email (email),
    KEY idx_customer_phone (phone),
    CONSTRAINT chk_customer_contact CHECK (email IS NOT NULL OR phone IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE reservation (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code CHAR(10) NOT NULL,
    customer_id BIGINT NOT NULL,
    reservation_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    crosses_midnight BOOLEAN NOT NULL DEFAULT FALSE,
    party_size SMALLINT UNSIGNED NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes VARCHAR(500) NULL,
    hold_expires_at DATETIME(6) NULL,
    cancelled_at DATETIME(6) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_reservation_code (code),
    KEY idx_reservation_date_status (reservation_date, status),
    KEY idx_reservation_status_hold (status, hold_expires_at),
    KEY idx_reservation_customer_date (customer_id, reservation_date),
    CONSTRAINT fk_reservation_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE RESTRICT,
    CONSTRAINT chk_reservation_crosses_midnight CHECK (
        (crosses_midnight + 0 = 0 AND end_time > start_time)
        OR (crosses_midnight + 0 = 1 AND end_time < start_time)),
    CONSTRAINT chk_reservation_party_size CHECK (party_size > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE reservation_table (
    reservation_id BIGINT NOT NULL,
    table_id BIGINT NOT NULL,
    PRIMARY KEY (reservation_id, table_id),
    CONSTRAINT fk_reservation_table_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id) ON DELETE CASCADE,
    CONSTRAINT fk_reservation_table_table FOREIGN KEY (table_id) REFERENCES restaurant_table (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE reservation_slot (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reservation_id BIGINT NOT NULL,
    table_id BIGINT NOT NULL,
    slot_date DATE NOT NULL,
    slot_start TIME NOT NULL,
    released_at DATETIME(6) NULL,
    active_slot TINYINT GENERATED ALWAYS AS (IF(released_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_reservation_slot_active (table_id, slot_date, slot_start, active_slot),
    KEY idx_reservation_slot_window (slot_date, table_id, released_at),
    CONSTRAINT fk_reservation_slot_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id) ON DELETE CASCADE,
    CONSTRAINT fk_reservation_slot_table FOREIGN KEY (table_id) REFERENCES restaurant_table (id) ON DELETE RESTRICT,
    CONSTRAINT chk_reservation_slot_minute CHECK (MINUTE(slot_start) IN (0, 30))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE table_occupancy (
    id BIGINT NOT NULL AUTO_INCREMENT,
    table_id BIGINT NOT NULL,
    reservation_id BIGINT NULL,
    order_id BIGINT NULL,
    seated_at DATETIME(6) NOT NULL,
    expected_release_at DATETIME(6) NULL,
    released_at DATETIME(6) NULL,
    active_table_id BIGINT GENERATED ALWAYS AS (IF(released_at IS NULL, table_id, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_table_occupancy_active (active_table_id),
    KEY idx_table_occupancy_table_released (table_id, released_at),
    KEY idx_table_occupancy_reservation (reservation_id),
    KEY idx_table_occupancy_order (order_id),
    CONSTRAINT fk_table_occupancy_table FOREIGN KEY (table_id) REFERENCES restaurant_table (id) ON DELETE RESTRICT,
    CONSTRAINT fk_table_occupancy_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id) ON DELETE RESTRICT,
    CONSTRAINT chk_table_occupancy_source CHECK (reservation_id IS NOT NULL OR order_id IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE opening_hours (
    id BIGINT NOT NULL AUTO_INCREMENT,
    day_of_week TINYINT UNSIGNED NOT NULL,
    opens_at TIME NOT NULL,
    closes_at TIME NOT NULL,
    crosses_midnight BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_opening_hours_day_opens (day_of_week, opens_at),
    CONSTRAINT chk_opening_hours_day CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT chk_opening_hours_cross CHECK (
        (crosses_midnight + 0 = 0 AND closes_at > opens_at)
        OR (crosses_midnight + 0 = 1 AND closes_at < opens_at))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE idempotency_key (
    id BIGINT NOT NULL AUTO_INCREMENT,
    scope VARCHAR(40) NOT NULL,
    key_value VARCHAR(80) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    state VARCHAR(20) NOT NULL DEFAULT 'PROCESSING',
    response_status SMALLINT NULL,
    response_body JSON NULL,
    created_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6) NULL,
    expires_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_idempotency_scope_key (scope, key_value),
    KEY idx_idempotency_expires (expires_at),
    CONSTRAINT chk_idempotency_state CHECK (state IN ('PROCESSING', 'COMPLETED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


