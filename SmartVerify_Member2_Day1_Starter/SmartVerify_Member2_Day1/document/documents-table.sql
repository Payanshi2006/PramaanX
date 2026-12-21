-- Draft documents table. Confirm application_id type with Member 1.
CREATE TABLE IF NOT EXISTS documents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    document_type_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(100) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    sha256_hash CHAR(64),
    status VARCHAR(40) NOT NULL DEFAULT 'UPLOADED',
    uploaded_by BIGINT,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_documents_application_id (application_id),
    KEY idx_documents_type_id (document_type_id),
    KEY idx_documents_sha256 (sha256_hash),
    CONSTRAINT fk_documents_type FOREIGN KEY (document_type_id)
        REFERENCES document_types(id)
) ENGINE=InnoDB;
