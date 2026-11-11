CREATE TABLE audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_at DATETIME(6) NOT NULL,
    actor_id BIGINT NULL,
    actor_email VARCHAR(160) COLLATE utf8mb4_0900_ai_ci NOT NULL,
    action VARCHAR(40) NOT NULL,
    resource_type VARCHAR(40) NOT NULL,
    resource_id VARCHAR(64) NULL,
    resource_version INT NULL,
    detail VARCHAR(1000) NULL,
    PRIMARY KEY (id),
    KEY idx_audit_log_action_event (action, event_at),
    KEY idx_audit_log_actor_event (actor_email, event_at),
    KEY idx_audit_log_event (event_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
