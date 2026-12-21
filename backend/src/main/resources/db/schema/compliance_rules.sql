-- Draft: configurable checklist rules
CREATE TABLE IF NOT EXISTS compliance_rules (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_code              VARCHAR(50)  NOT NULL UNIQUE,
    description            VARCHAR(500) NOT NULL,
    application_category   VARCHAR(50)  NOT NULL,
    rule_type              VARCHAR(30)  NOT NULL,  -- REQUIRED_DOCUMENT, EXPIRY_CHECK, MANUAL_CHECK
    required_document_type VARCHAR(50),
    mandatory              BOOLEAN      NOT NULL DEFAULT TRUE,
    active                 BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
