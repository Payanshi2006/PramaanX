-- SmartVerify / Member 2 — draft MySQL 8 schema
-- Confirm documents.id type/name with the document module before applying.

CREATE TABLE IF NOT EXISTS extracted_data (
    id BIGINT NOT NULL AUTO_INCREMENT,
    document_id BIGINT NOT NULL,
    extraction_method VARCHAR(30) NOT NULL,
    raw_text LONGTEXT,
    language_code VARCHAR(12),
    page_count INT,
    confidence_score DECIMAL(5,2),
    processing_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    error_message VARCHAR(1000),
    extracted_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_extracted_data_document (document_id),
    CONSTRAINT fk_extracted_data_document
        FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE
) ENGINE=InnoDB;
