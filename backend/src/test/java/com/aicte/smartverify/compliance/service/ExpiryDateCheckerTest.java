package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.entity.RuleType;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpiryDateCheckerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

    private final ExpiryDateChecker checker = new ExpiryDateChecker(
            Clock.fixed(Instant.parse("2026-12-26T10:00:00Z"), ZoneOffset.UTC));

    private ComplianceStatus check(boolean mandatory, DocumentSnapshot... documents) {
        ComplianceRule rule = ComplianceRule.builder()
                .ruleType(RuleType.EXPIRY_CHECK).mandatory(mandatory).build();
        return checker.check(rule, List.of(documents)).status();
    }

    private DocumentSnapshot doc(LocalDate expiry) {
        return new DocumentSnapshot(1L, "NOC", expiry, true);
    }

    @Test
    void expiredYesterdayIsNonCompliant() {
        assertEquals(ComplianceStatus.NON_COMPLIANT, check(true, doc(TODAY.minusDays(1))));
    }

    @Test
    void expiringTodayIsStillValid() {
        assertEquals(ComplianceStatus.COMPLIANT, check(true, doc(TODAY)));
    }

    @Test
    void oneExpiredAmongValidDocumentsFails() {
        assertEquals(ComplianceStatus.NON_COMPLIANT,
                check(true, doc(TODAY.plusYears(1)), doc(TODAY.minusYears(1))));
    }

    @Test
    void expiredUnderOptionalRuleGoesToReview() {
        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED, check(false, doc(TODAY.minusDays(1))));
    }

    @Test
    void unreadableExpiryGoesToReview() {
        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED, check(true, doc(null)));
    }

    @Test
    void noDocumentsIsNotApplicable() {
        assertEquals(ComplianceStatus.NOT_APPLICABLE, check(true));
    }

    @Test
    void expiringWithinThirtyDaysReturnsCompliantWithWarning() {
        ComplianceRule rule = ComplianceRule.builder()
                .ruleType(RuleType.EXPIRY_CHECK).mandatory(true).build();
        RuleOutcome fifteenDays = checker.check(rule, List.of(doc(TODAY.plusDays(15))));
        assertEquals(ComplianceStatus.COMPLIANT, fifteenDays.status());
        assertTrue(fifteenDays.reason().startsWith("WARNING:"));
        assertTrue(fifteenDays.reason().contains("15 days"));

        RuleOutcome thirtyDays = checker.check(rule, List.of(doc(TODAY.plusDays(30))));
        assertEquals(ComplianceStatus.COMPLIANT, thirtyDays.status());
        assertTrue(thirtyDays.reason().startsWith("WARNING:"));

        RuleOutcome thirtyOneDays = checker.check(rule, List.of(doc(TODAY.plusDays(31))));
        assertEquals(ComplianceStatus.COMPLIANT, thirtyOneDays.status());
        assertFalse(thirtyOneDays.reason().startsWith("WARNING:"));
    }
}
