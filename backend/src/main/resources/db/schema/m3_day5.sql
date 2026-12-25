-- For existing MySQL installations without Hibernate schema update.
ALTER TABLE document_comparisons
    ADD COLUMN advisory_analysis_id BIGINT NULL UNIQUE,
    ADD FOREIGN KEY (advisory_analysis_id) REFERENCES ai_analysis(id);
