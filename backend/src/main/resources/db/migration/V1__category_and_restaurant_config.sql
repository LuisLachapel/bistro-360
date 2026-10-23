CREATE TABLE category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL,
    slug VARCHAR(80) NOT NULL,
    description VARCHAR(255) NULL,
    display_order SMALLINT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    unique_name VARCHAR(80) GENERATED ALWAYS AS (IF(active, name, NULL)) STORED,
    unique_slug VARCHAR(80) GENERATED ALWAYS AS (IF(active, slug, NULL)) STORED,
    version INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_unique_name (unique_name),
    UNIQUE KEY uk_category_unique_slug (unique_slug),
    KEY idx_category_active_order (active, display_order, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE restaurant_config (
    id TINYINT NOT NULL,
    timezone VARCHAR(50) NOT NULL DEFAULT 'America/Santo_Domingo',
    currency CHAR(3) NOT NULL DEFAULT 'DOP',
    slot_minutes SMALLINT NOT NULL DEFAULT 30,
    meal_duration_minutes SMALLINT NOT NULL DEFAULT 90,
    reservation_hold_minutes SMALLINT NOT NULL DEFAULT 15,
    cancellation_window_hours SMALLINT NOT NULL DEFAULT 24,
    tax_rate DECIMAL(5,4) NOT NULL DEFAULT 0.1800,
    tip_rate DECIMAL(5,4) NOT NULL DEFAULT 0.1000,
    updated_at DATETIME(6) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT chk_restaurant_config_single_row CHECK (id = 1),
    CONSTRAINT chk_restaurant_config_slot_minutes CHECK (slot_minutes > 0),
    CONSTRAINT chk_restaurant_config_meal_duration CHECK (meal_duration_minutes > 0),
    CONSTRAINT chk_restaurant_config_reservation_hold CHECK (reservation_hold_minutes > 0),
    CONSTRAINT chk_restaurant_config_cancellation_window CHECK (cancellation_window_hours >= 0),
    CONSTRAINT chk_restaurant_config_tax_rate CHECK (tax_rate >= 0 AND tax_rate <= 1),
    CONSTRAINT chk_restaurant_config_tip_rate CHECK (tip_rate >= 0 AND tip_rate <= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO restaurant_config (
    id,
    timezone,
    currency,
    slot_minutes,
    meal_duration_minutes,
    reservation_hold_minutes,
    cancellation_window_hours,
    tax_rate,
    tip_rate,
    updated_at,
    version
) VALUES (
    1,
    'America/Santo_Domingo',
    'DOP',
    30,
    90,
    15,
    24,
    0.1800,
    0.1000,
    UTC_TIMESTAMP(6),
    0
);
