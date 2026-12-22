package com.aicte.smartverify.verification.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificationRecordTest {

    private static VerificationRecord pendingRecord() {
        return VerificationRecord.builder()
                .applicationId(10L)
                .documentId(20L)
                .method(VerificationMethod.QR)
                .build();
    }

    private static VerificationRecord recordWith(VerificationStatus status) {
        VerificationRecord record = pendingRecord();
        record.setStatus(status);
        return record;
    }

    @Test
    void newRecordStartsAsPending() {
        VerificationRecord record = pendingRecord();

        assertThat(record.getStatus()).isEqualTo(VerificationStatus.VERIFICATION_PENDING);
        assertThat(record.getCheckedAt()).isNull();
        assertThat(record.isVerified()).isFalse();
    }

    @Test
    void recordOutcomeStoresResultAndTimestamp() {
        VerificationRecord record = pendingRecord();

        record.recordOutcome(VerificationStatus.VERIFIED, "Certificate confirmed by portal", 7L);

        assertThat(record.getStatus()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(record.getResponseSummary()).isEqualTo("Certificate confirmed by portal");
        assertThat(record.getCheckedBy()).isEqualTo(7L);
        assertThat(record.getCheckedAt()).isNotNull();
        assertThat(record.isVerified()).isTrue();
    }

    @Test
    void automatedCheckHasNoCheckedByUser() {
        VerificationRecord record = pendingRecord();

        record.recordOutcome(VerificationStatus.MISMATCH_DETECTED, "Name differs from source", null);

        assertThat(record.getCheckedBy()).isNull();
        assertThat(record.getCheckedAt()).isNotNull();
    }

    @Test
    void recordOutcomeRejectsNull() {
        VerificationRecord record = pendingRecord();

        assertThatThrownBy(() -> record.recordOutcome(null, "summary", 1L))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @EnumSource(value = VerificationStatus.class, names = {"VERIFIED", "MISMATCH_DETECTED", "EXPIRED"})
    void definiteAnswersAreConclusive(VerificationStatus status) {
        assertThat(recordWith(status).isConclusive()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = VerificationStatus.class, names = {"VERIFICATION_PENDING", "SOURCE_UNAVAILABLE", "MANUAL_REVIEW_REQUIRED"})
    void unfinishedChecksAreNotConclusive(VerificationStatus status) {
        assertThat(recordWith(status).isConclusive()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = VerificationStatus.class, names = {"SOURCE_UNAVAILABLE", "MANUAL_REVIEW_REQUIRED"})
    void unavailableOrInconclusiveChecksNeedAPerson(VerificationStatus status) {
        assertThat(recordWith(status).needsHumanReview()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = VerificationStatus.class, names = {"VERIFIED", "MISMATCH_DETECTED", "EXPIRED", "VERIFICATION_PENDING"})
    void otherStatusesDoNotQueueForManualReview(VerificationStatus status) {
        assertThat(recordWith(status).needsHumanReview()).isFalse();
    }

    @Test
    void anUnavailableSourceIsNeverVerified() {
        VerificationRecord record = pendingRecord();

        record.recordOutcome(VerificationStatus.SOURCE_UNAVAILABLE, "Portal timed out", null);

        assertThat(record.isVerified()).isFalse();
    }

    @Test
    void everyStatusIsEitherConclusiveOrUnfinishedNeverBoth() {
        for (VerificationStatus status : VerificationStatus.values()) {
            VerificationRecord record = recordWith(status);
            assertThat(record.isConclusive() && record.needsHumanReview())
                    .as("status %s must not be both conclusive and awaiting a person", status)
                    .isFalse();
        }
    }
}
