package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.verification.dto.QrReadResult;
import com.aicte.smartverify.verification.dto.QrReadResult.QrReadStatus;
import com.aicte.smartverify.verification.dto.SignatureCheckResult;
import com.aicte.smartverify.verification.dto.SignatureCheckResult.SignatureOutcome;
import com.aicte.smartverify.verification.dto.UrlCheckResult;
import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import com.aicte.smartverify.verification.dto.VerificationRequest;
import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationSource;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import com.aicte.smartverify.verification.service.UnsupportedFormatHandler.FormatKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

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
            r.setId(42L);
            return r;
        });
    }

    @Test
    void allowlistedQrUrlSavesPendingWithSource() {
        stubSave();
        VerificationSource src = VerificationSource.builder().id(7L).name("AICTE Portal")
                .sourceType(VerificationMethod.QR).allowedDomain("verify.aicte-india.org").active(true).build();
        when(formatHandler.classify(any(), any(), any())).thenReturn(FormatKind.IMAGE_QR_SUPPORTED);
        when(qrReaderService.readFromBytes(any()))
                .thenReturn(QrReadResult.found("https://verify.aicte-india.org/1", "QR_CODE", 25.0));
        when(urlAllowlistChecker.check("https://verify.aicte-india.org/1"))
                .thenReturn(UrlCheckResult.allow("https://verify.aicte-india.org/1", "verify.aicte-india.org", src));

        VerificationRecordResponse res = service.verifyUploadedFile(
                10L, 100L, "qr.png", "image/png", new byte[]{1, 2}, null, null);

        assertThat(res.getStatus()).isEqualTo(VerificationStatus.VERIFICATION_PENDING);
        assertThat(res.getSourceId()).isEqualTo(7L);
        assertThat(res.isVerified()).isFalse();
    }

    @Test
    void untrustedUrlMissingQrPdfStubAndUnsupportedRouteToManualReview() {
        stubSave();
        when(urlAllowlistChecker.check("https://evil.test/x"))
                .thenReturn(UrlCheckResult.block("https://evil.test/x", "evil.test", "Not allowed"));
        assertThat(service.verifyDocument(10L, VerificationRequest.builder()
                .applicationId(100L).qrPayloadOverride("https://evil.test/x").build()).getStatus())
                .isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);

        when(formatHandler.classify(any(), any(), any())).thenReturn(FormatKind.IMAGE_QR_SUPPORTED);
        when(qrReaderService.readFromBytes(any()))
                .thenReturn(QrReadResult.of(QrReadStatus.MISSING_QR, 20.0, "No QR found"));
        assertThat(service.verifyUploadedFile(10L, 100L, "a.png", "image/png", new byte[]{1}, null, null).getStatus())
                .isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);

        when(formatHandler.classify(any(), any(), any())).thenReturn(FormatKind.PDF_DOCUMENT);
        when(signatureCheckService.checkSignature(any(), any()))
                .thenReturn(SignatureCheckResult.of(SignatureOutcome.NO_SIGNATURE, false, null, "No sig"));
        assertThat(service.verifyUploadedFile(10L, 100L, "a.pdf", "application/pdf", new byte[]{1}, null, null).getStatus())
                .isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);

        when(formatHandler.classify(any(), any(), any())).thenReturn(FormatKind.UNSUPPORTED);
        when(formatHandler.describeUnsupported(any(), any())).thenReturn("Unsupported");
        assertThat(service.verifyUploadedFile(10L, 100L, "x.exe", "bin", new byte[]{1}, null, null).getStatus())
                .isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
    }

    @Test
    void historyLatestAnd404Work() {
        VerificationRecord rec = VerificationRecord.builder().id(5L).applicationId(100L)
                .documentId(10L).method(VerificationMethod.QR).status(VerificationStatus.MANUAL_REVIEW_REQUIRED).build();
        when(recordRepository.findByDocumentIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(rec));
        when(recordRepository.findFirstByDocumentIdOrderByCreatedAtDesc(10L)).thenReturn(Optional.of(rec));
        when(recordRepository.findFirstByDocumentIdOrderByCreatedAtDesc(99L)).thenReturn(Optional.empty());

        assertThat(service.getHistory(10L)).hasSize(1);
        assertThat(service.getLatest(10L).getId()).isEqualTo(5L);
        assertThatThrownBy(() -> service.getLatest(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void invalidQrContentEmitsWarningAndManualReview() {
        stubSave();
        VerificationRecordResponse js = service.verifyDocument(10L, VerificationRequest.builder()
                .applicationId(100L).qrPayloadOverride("javascript:alert(1)").build());
        assertThat(js.getStatus()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(js.getResponseSummary()).startsWith("Invalid QR content warning:");

        VerificationRecordResponse ctrl = service.verifyDocument(10L, VerificationRequest.builder()
                .applicationId(100L).qrPayloadOverride("abc\u0000def").build());
        assertThat(ctrl.getStatus()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(ctrl.getResponseSummary()).startsWith("Invalid QR content warning:");

        VerificationRecordResponse huge = service.verifyDocument(10L, VerificationRequest.builder()
                .applicationId(100L).qrPayloadOverride("x".repeat(2050)).build());
        assertThat(huge.getStatus()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(huge.getResponseSummary()).startsWith("Invalid QR content warning:");
    }
}
