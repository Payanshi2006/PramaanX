-- MySQL 8.0.16+ draft
CREATE TABLE document_comparisons (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    left_version_id BIGINT NOT NULL,
    right_version_id BIGINT NOT NULL,
    method VARCHAR(16) NOT NULL,
    rule_version VARCHAR(32) NOT NULL,
    outcome VARCHAR(16) NOT NULL,
    UNIQUE KEY uq_pair (left_version_id, right_version_id, method, rule_version),
    INDEX ix_right_version (right_version_id),
    CHECK (left_version_id < right_version_id),
    CHECK (method IN ('SHA256','FIELDS')),
    CHECK (outcome IN ('MATCH','DIFFERENT','INCONCLUSIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
