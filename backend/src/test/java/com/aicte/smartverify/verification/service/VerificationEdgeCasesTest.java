package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import com.aicte.smartverify.verification.dto.VerificationRequest;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationEdgeCasesTest {

    @Mock private QrReaderService qrReaderService;
    @Mock private SafeUrlAllowlistChecker urlAllowlistChecker;
    @Mock private SignatureCheckService signatureCheckService;
    @Mock private UnsupportedFormatHandler formatHandler;
    @Mock private VerificationRecordRepository recordRepository;

    @InjectMocks
    private VerificationService service;

    private void stubSave() {
        when(recordRepository.save(any(VerificationRecord.class))).thenAnswer(inv -> {
            VerificationRecord r = inv.getArgument(0);
            r.setId(99L);
            return r;
        });
    }

    @Test
    void rejectsNonPositiveIdsAndInvalidBase64() {
        VerificationRequest req = VerificationRequest.builder().applicationId(10L).build();
        assertThatThrownBy(() -> service.verifyDocument(0L, req)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.verifyDocument(-1L, req)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getHistory(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getLatest(0L)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getApplicationSummary(-5L)).isInstanceOf(IllegalArgumentException.class);

        VerificationRequest badBase64 = VerificationRequest.builder()
                .applicationId(10L).fileContentBase64("%%%not-base64%%%").build();
        assertThatThrownBy(() -> service.verifyDocument(5L, badBase64))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Base64");
    }

    @Test
    void blocksDataFileAndVbscriptQrSchemesWithoutOpening() {
        stubSave();
        for (String payload : new String[]{
                "data:text/html,<script>alert(1)</script>",
                "file:///etc/passwd",
                "vbscript:msgbox(1)"
        }) {
            VerificationRecordResponse res = service.verifyDocument(10L, VerificationRequest.builder()
                    .applicationId(100L).qrPayloadOverride(payload).build());
            assertThat(res.getStatus()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
            assertThat(res.getResponseSummary()).startsWith("Invalid QR content warning:");
            assertThat(res.isVerified()).isFalse();
        }
    }

    @Test
    void plainTextQrPayloadRoutesToManualReviewNotVerified() {
        stubSave();
        VerificationRecordResponse res = service.verifyDocument(10L, VerificationRequest.builder()
                .applicationId(100L).qrPayloadOverride("AICTE-EOA-2026-REF-42").build());

        assertThat(res.getStatus()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(res.isVerified()).isFalse();
        assertThat(res.isNeedsHumanReview()).isTrue();
    }
}
