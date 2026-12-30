package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.entity.RuleType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequiredDocumentCheckTest {

    private final RequiredDocumentCheck check = new RequiredDocumentCheck();

    private ComplianceRule rule(String docType, boolean mandatory) {
        return ComplianceRule.builder()
                .ruleCode("EOA-DOC-02")
                .ruleType(RuleType.REQUIRED_DOCUMENT)
                .requiredDocumentType(docType)
                .mandatory(mandatory)
                .build();
    }

    @Test
    void missingMandatoryDocumentIsNonCompliant() {
        RuleOutcome outcome = check.check(rule("FIRE_NOC", true), List.of(
                new DocumentSnapshot(1L, "AFFIDAVIT", LocalDate.now().plusMonths(6), false)));

        assertEquals(ComplianceStatus.NON_COMPLIANT, outcome.status());
        assertNull(outcome.documentId());
        assertTrue(outcome.reason().contains("FIRE_NOC"));
    }

    @Test
    void emptyDocumentListFailsMandatoryRule() {
        RuleOutcome outcome = check.check(rule("AFFILIATION_LETTER", true), List.of());

        assertEquals(ComplianceStatus.NON_COMPLIANT, outcome.status());
        assertNull(outcome.documentId());
        assertEquals("Missing required document: AFFILIATION_LETTER", outcome.reason());
    }

    @Test
    void missingOptionalDocumentIsNotApplicable() {
        RuleOutcome outcome = check.check(rule("FACULTY_ROSTER", false), List.of());

        assertEquals(ComplianceStatus.NOT_APPLICABLE, outcome.status());
        assertNull(outcome.documentId());
        assertTrue(outcome.reason().contains("Optional document not uploaded"));
    }

    @Test
    void matchesDocumentTypeCaseInsensitivelyWithSpaces() {
        RuleOutcome outcome = check.check(rule("FIRE_NOC", true), List.of(
                new DocumentSnapshot(42L, " fire   noc ", LocalDate.now().plusYears(1), true)));

        assertEquals(ComplianceStatus.COMPLIANT, outcome.status());
        assertEquals(42L, outcome.documentId());
    }

    @Test
    void matchesFirstRelevantDocumentWhenMultipleExist() {
        RuleOutcome outcome = check.check(rule("NOC", true), List.of(
                new DocumentSnapshot(7L, "AFFIDAVIT", null, false),
                new DocumentSnapshot(15L, "NOC", LocalDate.now().plusDays(10), true),
                new DocumentSnapshot(19L, "NOC", LocalDate.now().plusYears(1), true)));

        assertEquals(ComplianceStatus.COMPLIANT, outcome.status());
        assertEquals(15L, outcome.documentId());
    }
}
