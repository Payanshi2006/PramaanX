-- MySQL 8.0.16+ draft
-- Catalog of accepted AICTE document types (aligned with compliance_rules.required_document_type)
CREATE TABLE IF NOT EXISTS document_types (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code               VARCHAR(50)  NOT NULL UNIQUE,
    name               VARCHAR(150) NOT NULL,
    description        VARCHAR(500) NULL,
    allowed_mime_types VARCHAR(255) NOT NULL DEFAULT 'application/pdf,image/jpeg,image/png',
    max_size_bytes     BIGINT       NOT NULL DEFAULT 10485760,
    ocr_required       BOOLEAN      NOT NULL DEFAULT FALSE,
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CHECK (max_size_bytes > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
