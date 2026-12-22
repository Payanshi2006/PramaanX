-- MySQL 8.0.16+ draft
-- Run after documents.sql
-- Stores immutable version snapshots of uploaded documents referenced by M2 extraction and M3 comparisons
CREATE TABLE IF NOT EXISTS document_versions (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    document_id       BIGINT       NOT NULL,
    version_number    INT          NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_key       VARCHAR(255) NOT NULL UNIQUE,
    mime_type         VARCHAR(100) NOT NULL,
    file_size_bytes   BIGINT       NOT NULL,
    sha256_digest     BINARY(32)   NOT NULL,
    uploaded_by       BIGINT       NOT NULL,
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_doc_ver_document FOREIGN KEY (document_id) REFERENCES documents(id),
    CONSTRAINT uq_doc_version UNIQUE (document_id, version_number),
    INDEX idx_doc_ver_hash (sha256_digest, file_size_bytes),
    CHECK (version_number >= 1),
    CHECK (file_size_bytes > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
