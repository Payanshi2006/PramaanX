-- Draft: registry of authorised verification sources
CREATE TABLE IF NOT EXISTS verification_sources (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(150) NOT NULL UNIQUE,
    source_type     VARCHAR(30)  NOT NULL,  -- QR, DIGITAL_SIGNATURE, API, PORTAL, MANUAL
    allowed_domain  VARCHAR(255),           -- used to validate URLs read from QR codes
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
