-- Draft: one row per verification attempt (history is kept)
-- Run after verification_sources.sql
-- TODO: add foreign keys for application_id and document_id once M1 and M2 tables exist
CREATE TABLE IF NOT EXISTS verification_records (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id    BIGINT       NOT NULL,
    document_id       BIGINT       NOT NULL,
    source_id         BIGINT,
    method            VARCHAR(30)  NOT NULL,
    status            VARCHAR(30)  NOT NULL DEFAULT 'VERIFICATION_PENDING',
    reference_number  VARCHAR(150),
    response_summary  TEXT,
    checked_by        BIGINT,                 -- NULL for automated checks
    checked_at        TIMESTAMP    NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vrec_source FOREIGN KEY (source_id) REFERENCES verification_sources(id),
    INDEX idx_vrec_document (document_id),
    INDEX idx_vrec_application (application_id)
);
