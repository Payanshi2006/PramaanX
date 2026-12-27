-- Draft: result of each rule for an application
-- Run after compliance_rules.sql
-- TODO: add foreign keys for application_id and document_id once M1 and M2 tables exist
CREATE TABLE IF NOT EXISTS compliance_results (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id  BIGINT       NOT NULL,
    rule_id         BIGINT       NOT NULL,
    document_id     BIGINT,                 -- evidence; NULL if the document is missing
    status           VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    reason           VARCHAR(500),
    evaluated_at     TIMESTAMP    NULL,
    overridden       BOOLEAN      NOT NULL DEFAULT FALSE,
    override_comment VARCHAR(500),
    overridden_by    BIGINT,
    overridden_at    TIMESTAMP    NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cres_rule FOREIGN KEY (rule_id) REFERENCES compliance_rules(id),
    INDEX idx_cres_application (application_id)
);
