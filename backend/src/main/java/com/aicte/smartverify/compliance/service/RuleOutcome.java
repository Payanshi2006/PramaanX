package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;

/** Result of one check before it is saved. documentId is the evidence, if any. */
public record RuleOutcome(ComplianceStatus status, String reason, Long documentId) {
}
