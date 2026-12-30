package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerificationGateTest {

    private final VerificationGate gate = new VerificationGate();

    private RuleOutcome passing() {
        return new RuleOutcome(ComplianceStatus.COMPLIANT, "Required document is uploaded", 10L);
    }

    private VerificationRecord record(VerificationStatus status, boolean activeSource) {
        VerificationSource src = VerificationSource.builder()
                .name("Demo Source")
                .active(activeSource)
                .build();
        return VerificationRecord.builder()
                .applicationId(1L)
                .documentId(10L)
                .source(src)
                .status(status)
                .build();
    }

    @Test
    void sourceUnavailableNeverPassesAsVerifiedOrCompliant() {
        RuleOutcome outcome = gate.apply(passing(), 10L, record(VerificationStatus.SOURCE_UNAVAILABLE, true));

        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED, outcome.status());
        assertNotEquals(ComplianceStatus.COMPLIANT, outcome.status());
        assertTrue(outcome.reason().toLowerCase().contains("unavailable"));
    }

    @Test
    void pendingAndInconclusiveStatesRequireManualReview() {
        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED,
                gate.apply(passing(), 10L, record(VerificationStatus.VERIFICATION_PENDING, true)).status());
        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED,
                gate.apply(passing(), 10L, record(VerificationStatus.MANUAL_REVIEW_REQUIRED, true)).status());
    }

    @Test
    void mismatchAndExpiredVerificationMarkNonCompliant() {
        assertEquals(ComplianceStatus.NON_COMPLIANT,
                gate.apply(passing(), 10L, record(VerificationStatus.MISMATCH_DETECTED, true)).status());
        assertEquals(ComplianceStatus.NON_COMPLIANT,
                gate.apply(passing(), 10L, record(VerificationStatus.EXPIRED, true)).status());
    }

    @Test
    void verifiedRecordFromInactiveSourceStillRequiresManualReview() {
        RuleOutcome outcome = gate.apply(passing(), 10L, record(VerificationStatus.VERIFIED, false));

        assertEquals(ComplianceStatus.MANUAL_REVIEW_REQUIRED, outcome.status());
        assertTrue(outcome.reason().toLowerCase().contains("no longer supported"));
    }

    @Test
    void verifiedRecordFromActiveSourcePreservesPass() {
        RuleOutcome outcome = gate.apply(passing(), 10L, record(VerificationStatus.VERIFIED, true));

        assertEquals(ComplianceStatus.COMPLIANT, outcome.status());
    }

    @Test
    void nonCompliantOutcomeIsNotMaskedByVerificationStatus() {
        RuleOutcome failing = new RuleOutcome(ComplianceStatus.NON_COMPLIANT, "Expired", 10L);

        assertEquals(ComplianceStatus.NON_COMPLIANT,
                gate.apply(failing, 10L, record(VerificationStatus.VERIFIED, true)).status());
    }

    @ParameterizedTest
    @EnumSource(value = VerificationStatus.class, names = {"VERIFIED"}, mode = EnumSource.Mode.EXCLUDE)
    void everyNonVerifiedStatusBlocksAutomaticPass(VerificationStatus status) {
        RuleOutcome outcome = gate.apply(passing(), 10L, record(status, true));
        assertNotEquals(ComplianceStatus.COMPLIANT, outcome.status());
    }
}
