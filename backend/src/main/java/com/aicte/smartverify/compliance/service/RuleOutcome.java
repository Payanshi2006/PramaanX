package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;

/**
 * In-memory outcome of evaluating a single compliance rule before persistence.
 *
 * @param status     resulting advisory compliance status
 * @param reason     human-readable explanation shown on the checklist UI
 * @param documentId evidence document ID, or {@code null} when no document matched
 */
public record RuleOutcome(ComplianceStatus status, String reason, Long documentId) {
}
