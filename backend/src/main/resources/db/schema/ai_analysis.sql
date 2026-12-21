-- MySQL 8.0.16+ draft
CREATE TABLE ai_analysis (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    document_version_id BIGINT NOT NULL,
    model_name VARCHAR(128) NOT NULL,
    prompt_version VARCHAR(32) NOT NULL,
    run_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    result_json JSON NULL,
    error_code VARCHAR(64) NULL,
    INDEX ix_analysis_version (document_version_id, created_at),
    CHECK (run_status IN ('PENDING','SUCCEEDED','FAILED')),
    CHECK ((run_status = 'SUCCEEDED') = (result_json IS NOT NULL)),
    CHECK ((run_status = 'FAILED') = (error_code IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
