package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceSummary;
import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ComplianceEvaluationEdgeCasesTest {

    private final ComplianceRuleService rules = mock(ComplianceRuleService.class);
    private final VerificationRecordRepository records = mock(VerificationRecordRepository.class);
    private final ComplianceEvaluationService evaluation = new ComplianceEvaluationService(
            rules, records, new RequiredDocumentCheck(), new ExpiryDateChecker(), new VerificationGate());

    @Test
    void emptyRuleSetThrowsClearErrorInsteadOfReportingCompliant() {
        when(rules.findActiveRules("UNKNOWN")).thenReturn(List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> evaluation.evaluate(1L, "UNKNOWN", List.of()));
        assertTrue(ex.getMessage().contains("No active compliance rules"));
    }

    @Test
    void rejectsNonPositiveOrNullApplicationId() {
        assertThrows(IllegalArgumentException.class, () -> evaluation.evaluate(null, "EOA", List.of()));
        assertThrows(IllegalArgumentException.class, () -> evaluation.evaluate(0L, "EOA", List.of()));
        assertThrows(IllegalArgumentException.class, () -> evaluation.evaluate(-5L, "EOA", List.of()));
    }

    @Test
    void summaryScoreCalculatorHandlesEmptyRuleListSafely() {
        ComplianceSummary summary = new SummaryScoreCalculator().calculate(List.of());

        assertEquals(0, summary.score());
        assertEquals(0, summary.total());
        assertEquals(ComplianceStatus.PENDING, summary.overallStatus());
    }

    @Test
    void staleVerificationRecordCreatedBeforeReuploadIsIgnored() {
        ComplianceRule rule = ComplianceRule.builder()
                .id(1L).ruleCode("EOA-DOC-01").ruleType(RuleType.REQUIRED_DOCUMENT)
                .requiredDocumentType("NOC").mandatory(true).build();
        when(rules.findActiveRules("EOA")).thenReturn(List.of(rule));

        VerificationRecord stale = VerificationRecord.builder()
                .applicationId(1L).documentId(10L).status(VerificationStatus.MISMATCH_DETECTED).build();
        stale.setCreatedAt(Instant.parse("2026-12-01T00:00:00Z"));
        when(records.findByApplicationIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(stale));

        DocumentSnapshot reuploaded = new DocumentSnapshot(
                10L, "NOC", LocalDate.now().plusYears(1), true, Instant.parse("2026-12-10T00:00:00Z"));

        Map<ComplianceRule, RuleOutcome> result = evaluation.evaluate(1L, "EOA", List.of(reuploaded));
        assertEquals(ComplianceStatus.COMPLIANT, result.get(rule).status());
        assertTrue(result.get(rule).reason().contains("not yet run"));
    }

    @Test
    void multiDocumentExpiryCheckPreservesWarningWithoutDuplicateSuffix() {
        ComplianceRule rule = ComplianceRule.builder()
                .id(2L).ruleCode("EOA-EXP-01").ruleType(RuleType.EXPIRY_CHECK)
                .requiredDocumentType("FIRE_NOC").mandatory(true).build();
        when(rules.findActiveRules("EOA")).thenReturn(List.of(rule));
        when(records.findByApplicationIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        DocumentSnapshot soon = new DocumentSnapshot(11L, "FIRE_NOC", LocalDate.now().plusDays(10), true);
        DocumentSnapshot later = new DocumentSnapshot(12L, "FIRE_NOC", LocalDate.now().plusYears(1), true);

        RuleOutcome outcome = evaluation.evaluate(1L, "EOA", List.of(soon, later)).get(rule);
        assertEquals(ComplianceStatus.COMPLIANT, outcome.status());
        assertEquals(11L, outcome.documentId());
        assertTrue(outcome.reason().startsWith("WARNING:"));
        assertEquals(1, outcome.reason().split("source verification not yet run", -1).length - 1);
    }
}
