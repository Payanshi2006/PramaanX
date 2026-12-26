-- MySQL 8.0.16+ Day 5 integration migration (v2)
-- Run AFTER Hibernate creates M1 tables (roles, users, institutions, user_institutions, applications)
-- and after M2/M3/M4 draft tables are created.
--
-- Cascade policy (audit-safe):
--   * Required audit/regulatory records use ON DELETE RESTRICT so deleting an application,
--     institution, user, or document cannot silently wipe verification evidence or history.
--   * Optional references (checked_by, compliance_results.document_id) use ON DELETE SET NULL.
--
-- Note: If Hibernate auto-created tables with different column types/constraints or already added
--       these foreign keys, verify SHOW CREATE TABLE <table> before applying in an existing DB.

-- M2: documents -> M1 (applications, institutions, users)
ALTER TABLE documents
    ADD CONSTRAINT fk_doc_application
        FOREIGN KEY (application_id) REFERENCES applications(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_doc_institution
        FOREIGN KEY (institution_id) REFERENCES institutions(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_doc_uploaded_by
        FOREIGN KEY (uploaded_by) REFERENCES users(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

-- M2: document_versions -> M1 (users)
ALTER TABLE document_versions
    ADD CONSTRAINT fk_doc_ver_uploaded_by
        FOREIGN KEY (uploaded_by) REFERENCES users(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

-- M3: ai_analysis -> M2 (document_versions)
ALTER TABLE ai_analysis
    ADD CONSTRAINT fk_ai_analysis_version
        FOREIGN KEY (document_version_id) REFERENCES document_versions(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

-- M3: document_comparisons -> M2 (document_versions)
ALTER TABLE document_comparisons
    ADD CONSTRAINT fk_doc_comp_left_version
        FOREIGN KEY (left_version_id) REFERENCES document_versions(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_doc_comp_right_version
        FOREIGN KEY (right_version_id) REFERENCES document_versions(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

-- M4: verification_records -> M1 (applications, users) & M2 (documents)
ALTER TABLE verification_records
    ADD CONSTRAINT fk_vrec_application
        FOREIGN KEY (application_id) REFERENCES applications(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_vrec_document
        FOREIGN KEY (document_id) REFERENCES documents(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_vrec_checked_by
        FOREIGN KEY (checked_by) REFERENCES users(id)
        ON DELETE SET NULL ON UPDATE RESTRICT;

-- M4: compliance_results -> M1 (applications) & M2 (documents)
ALTER TABLE compliance_results
    ADD CONSTRAINT fk_cres_application
        FOREIGN KEY (application_id) REFERENCES applications(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_cres_document
        FOREIGN KEY (document_id) REFERENCES documents(id)
        ON DELETE SET NULL ON UPDATE RESTRICT;
