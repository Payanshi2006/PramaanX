package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceSummary;
import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Runs the full seeded EOA rule catalog against synthetic demo pack documents. */
class DemoPackChecklistTest {

    private List<ComplianceRule> seededRules() {
        return M4DefaultRuleCatalog.EOA_RULES.stream()
                .map(s -> ComplianceRule.builder()
                        .ruleCode(s.ruleCode())
                        .description(s.description())
                        .applicationCategory(s.applicationCategory())
                        .ruleType(s.ruleType())
                        .requiredDocumentType(s.requiredDocumentType())
                        .mandatory(s.mandatory())
                        .active(true)
                        .build())
                .toList();
    }

    @Test
    void evaluatesCompleteDemoPackWithManualSpotCheckPending() {
        ComplianceRuleService rules = mock(ComplianceRuleService.class);
        VerificationRecordRepository records = mock(VerificationRecordRepository.class);
        when(rules.findActiveRules("EOA")).thenReturn(seededRules());
        when(records.findByApplicationIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        List<DocumentSnapshot> docs = List.of(
                new DocumentSnapshot(1L, "AFFILIATION_LETTER", null, false),
                new DocumentSnapshot(2L, "FIRE_NOC", LocalDate.now().plusMonths(6), true),
                new DocumentSnapshot(3L, "LAND_CERTIFICATE", null, false),
                new DocumentSnapshot(4L, "BUILDING_SAFETY", LocalDate.now().plusYears(1), true)
        );

        ComplianceEvaluationService service = new ComplianceEvaluationService(
                rules, records, new RequiredDocumentCheck(), new ExpiryDateChecker(), new VerificationGate());
        Map<String, ComplianceStatus> byCode = service.evaluate(1L, "EOA", docs).entrySet().stream()
                .collect(Collectors.toMap(e -> e.getKey().getRuleCode(), e -> e.getValue().status()));

        assertEquals(ComplianceStatus.COMPLIANT, byCode.get("EOA-DOC-01"));
        assertEquals(ComplianceStatus.COMPLIANT, byCode.get("EOA-DOC-02"));
        assertEquals(ComplianceStatus.COMPLIANT, byCode.get("EOA-DOC-03"));
        assertEquals(ComplianceStatus.COMPLIANT, byCode.get("EOA-DOC-04"));
        assertEquals(ComplianceStatus.COMPLIANT, byCode.get("EOA-EXP-01"));
        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED, byCode.get("EOA-MAN-01"));

        ComplianceSummary summary = new SummaryScoreCalculator().calculate(List.copyOf(byCode.values()));
        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED, summary.overallStatus());
        assertEquals(5, summary.compliant());
        assertEquals(1, summary.manualReview());
    }
}
