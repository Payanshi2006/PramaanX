-- MySQL 8.0.16+ draft
-- Run after document_types.sql
-- TODO: add foreign keys for application_id, institution_id, and uploaded_by once M1 tables exist
-- Note: document_versions table will be added on Day 2 to store immutable version snapshots referenced by M3
CREATE TABLE IF NOT EXISTS documents (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    application_id    BIGINT       NOT NULL,
    institution_id    BIGINT       NOT NULL,
    document_type_id  BIGINT       NOT NULL,
    uploaded_by       BIGINT       NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_key       VARCHAR(255) NOT NULL UNIQUE,
    mime_type         VARCHAR(100) NOT NULL,
    file_size_bytes   BIGINT       NOT NULL,
    sha256_digest     BINARY(32)   NOT NULL,
    status            VARCHAR(24)  NOT NULL DEFAULT 'UPLOADED',
    current_version   INT          NOT NULL DEFAULT 1,
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_doc_type FOREIGN KEY (document_type_id) REFERENCES document_types(id),
    INDEX idx_doc_application (application_id, document_type_id),
    INDEX idx_doc_inst_hash (institution_id, sha256_digest, file_size_bytes),
    INDEX idx_doc_status (status),
    CHECK (file_size_bytes > 0),
    CHECK (current_version >= 1),
    CHECK (status IN ('UPLOADED', 'PROCESSING', 'EXTRACTED', 'FAILED', 'ARCHIVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
