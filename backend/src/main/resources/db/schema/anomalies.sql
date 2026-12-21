-- MySQL 8.0.16+ draft
CREATE TABLE anomalies (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    analysis_id BIGINT NULL,
    comparison_id BIGINT NULL,
    anomaly_type VARCHAR(32) NOT NULL,
    field_name VARCHAR(64) NULL,
    severity VARCHAR(12) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    evidence JSON NOT NULL,
    INDEX ix_review (status, severity, created_at),
    FOREIGN KEY (analysis_id) REFERENCES ai_analysis(id),
    FOREIGN KEY (comparison_id) REFERENCES document_comparisons(id),
    CHECK ((analysis_id IS NULL) <> (comparison_id IS NULL)),
    CHECK (severity IN ('LOW','MEDIUM','HIGH')),
    CHECK (status IN ('OPEN','IN_REVIEW','CONFIRMED','DISMISSED','RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
