-- MySQL 8.0.16+ draft
-- Run after documents.sql
-- TODO: add foreign key for document_version_id once document_versions table is finalized on Day 2
CREATE TABLE IF NOT EXISTS extracted_data (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    document_id         BIGINT        NOT NULL,
    document_version_id BIGINT        NULL,
    extraction_method   VARCHAR(24)   NOT NULL,
    extraction_status   VARCHAR(24)   NOT NULL DEFAULT 'PENDING',
    page_count          INT           NULL,
    raw_text            LONGTEXT      NULL,
    structured_fields   JSON          NULL,
    confidence_score    DECIMAL(5, 2) NULL,
    readable            BOOLEAN       NOT NULL DEFAULT TRUE,
    error_message       VARCHAR(500)  NULL,
    extracted_at        DATETIME(6)   NULL,
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_ext_document FOREIGN KEY (document_id) REFERENCES documents(id),
    INDEX idx_ext_document (document_id, created_at),
    INDEX idx_ext_version (document_version_id),
    INDEX idx_ext_status (extraction_status),
    CHECK (extraction_method IN ('PDFBOX', 'TESSERACT', 'HYBRID')),
    CHECK (extraction_status IN ('PENDING', 'COMPLETED', 'FAILED')),
    CHECK (page_count IS NULL OR page_count >= 1),
    CHECK (confidence_score IS NULL OR (confidence_score >= 0.00 AND confidence_score <= 100.00))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
