package com.aicte.smartverify.compliance.entity;

/**
 * What a compliance rule checks. Stored as text in {@code compliance_rules.rule_type}.
 */
public enum RuleType {

    /** A specific document must be present in the application. */
    REQUIRED_DOCUMENT,

    /** Documents must not be expired (optionally limited to one document type). */
    EXPIRY_CHECK,

    /** An authorised official must review the item; the system cannot decide it. */
    MANUAL_CHECK;

    /** Only required-document rules must name the document type they look for. */
    public boolean requiresDocumentType() {
        return this == REQUIRED_DOCUMENT;
    }

    /** Manual checks are always routed to a person. */
    public boolean isAlwaysManual() {
        return this == MANUAL_CHECK;
    }
}
