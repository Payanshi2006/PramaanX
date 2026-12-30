package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.repository.ComplianceResultRepository;
import com.aicte.smartverify.verification.dto.ManualReviewItem;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ManualReviewQueueServiceTest {

    @Test
    void mergesWaitingVerificationAndComplianceItemsOldestFirstWithoutNPlusOne() {
        VerificationRecordRepository records = mock(VerificationRecordRepository.class);
        ComplianceResultRepository results = mock(ComplianceResultRepository.class);

        VerificationRecord older = VerificationRecord.builder()
                .id(10L).applicationId(1L).documentId(100L)
                .status(VerificationStatus.SOURCE_UNAVAILABLE)
                .responseSummary("Portal timeout").build();
        older.setCreatedAt(Instant.parse("2026-12-20T09:00:00Z"));

        VerificationRecord newer = VerificationRecord.builder()
                .id(11L).applicationId(2L).documentId(200L)
                .status(VerificationStatus.MANUAL_REVIEW_REQUIRED)
                .responseSummary("QR blurry").build();
        newer.setCreatedAt(Instant.parse("2026-12-22T09:00:00Z"));

        ComplianceRule rule = ComplianceRule.builder().ruleCode("EOA-MAN-01").build();
        ComplianceResult complianceItem = ComplianceResult.builder()
                .applicationId(1L).rule(rule).documentId(101L)
                .status(ComplianceStatus.MANUAL_REVIEW_REQUIRED)
                .reason("Needs official check")
                .evaluatedAt(Instant.parse("2026-12-21T09:00:00Z"))
                .build();

        when(records.findLatestByStatusInOrderByCreatedAtAsc(anyCollection())).thenReturn(List.of(older, newer));
        when(results.findWithRuleByStatus(ComplianceStatus.MANUAL_REVIEW_REQUIRED))
                .thenReturn(List.of(complianceItem));

        ManualReviewQueueService service = new ManualReviewQueueService(records, results);
        List<ManualReviewItem> queue = service.getQueue();

        assertThat(queue).hasSize(3);
        assertThat(queue).extracting(ManualReviewItem::source)
                .containsExactly("VERIFICATION", "COMPLIANCE", "VERIFICATION");
        assertThat(queue.get(1).reason()).contains("EOA-MAN-01");
        verify(records, never()).findFirstByDocumentIdOrderByCreatedAtDesc(100L);
        verify(records, never()).findFirstByDocumentIdOrderByCreatedAtDesc(200L);
    }

    @Test
    void returnsEmptyQueueWhenNothingAwaitsReview() {
        VerificationRecordRepository records = mock(VerificationRecordRepository.class);
        ComplianceResultRepository results = mock(ComplianceResultRepository.class);
        when(records.findLatestByStatusInOrderByCreatedAtAsc(anyCollection())).thenReturn(List.of());
        when(results.findWithRuleByStatus(ComplianceStatus.MANUAL_REVIEW_REQUIRED)).thenReturn(List.of());

        assertThat(new ManualReviewQueueService(records, results).getQueue()).isEmpty();
    }
}
