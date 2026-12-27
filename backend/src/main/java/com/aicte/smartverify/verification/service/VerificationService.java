package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.verification.dto.QrReadResult;
import com.aicte.smartverify.verification.dto.UrlCheckResult;
import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import com.aicte.smartverify.verification.dto.VerificationRequest;
import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import com.aicte.smartverify.verification.service.UnsupportedFormatHandler.FormatKind;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs Day 3 verification checks (format -> QR -> URL allowlist / PDF signature stub)
 * and saves every attempt as an immutable {@link VerificationRecord}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationService {

    private final QrReaderService qrReaderService;
    private final SafeUrlAllowlistChecker urlAllowlistChecker;
    private final SignatureCheckService signatureCheckService;
    private final UnsupportedFormatHandler formatHandler;
    private final VerificationRecordRepository recordRepository;

    @Transactional
    public VerificationRecordResponse verifyDocument(Long documentId, VerificationRequest request) {
        validatePositive(documentId, "documentId");
        byte[] content = decodeBase64(request.getFileContentBase64());
        return runAndSave(documentId, request.getApplicationId(), request.getFileName(),
                request.getContentType(), content, request.getReferenceNumber(),
                request.getQrPayloadOverride(), request.getCheckedByUserId());
    }

    @Transactional
    public VerificationRecordResponse verifyUploadedFile(
            Long documentId, Long applicationId, String fileName, String contentType,
            byte[] fileBytes, String referenceNumber, Long checkedByUserId) {
        validatePositive(documentId, "documentId");
        validatePositive(applicationId, "applicationId");
        return runAndSave(documentId, applicationId, fileName, contentType,
                fileBytes, referenceNumber, null, checkedByUserId);
    }

    @Transactional(readOnly = true)
    public List<VerificationRecordResponse> getHistory(Long documentId) {
        validatePositive(documentId, "documentId");
        return recordRepository.findByDocumentIdOrderByCreatedAtDesc(documentId).stream()
                .map(VerificationRecordResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public VerificationRecordResponse getLatest(Long documentId) {
        validatePositive(documentId, "documentId");
        return recordRepository.findFirstByDocumentIdOrderByCreatedAtDesc(documentId)
                .map(VerificationRecordResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Verification record", "documentId", documentId));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getApplicationSummary(Long applicationId) {
        validatePositive(applicationId, "applicationId");
        Map<String, Long> summary = new LinkedHashMap<>();
        for (VerificationStatus s : VerificationStatus.values()) {
            summary.put(s.name(), 0L);
        }
        for (Object[] row : recordRepository.countGroupedByStatus(applicationId)) {
            summary.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        return summary;
    }

    private VerificationRecordResponse runAndSave(
            Long documentId, Long applicationId, String fileName, String contentType,
            byte[] content, String referenceNumber, String qrOverride, Long checkedBy) {

        VerificationRecord record = VerificationRecord.builder()
                .applicationId(applicationId)
                .documentId(documentId)
                .referenceNumber((referenceNumber == null || referenceNumber.isBlank()) ? null : referenceNumber.trim())
                .method(VerificationMethod.QR)
                .build();

        if (qrOverride != null && !qrOverride.isBlank()) {
            handleQrPayload(record, qrOverride.trim(), checkedBy);
        } else {
            FormatKind kind = formatHandler.classify(fileName, contentType, content);
            switch (kind) {
                case UNSUPPORTED -> {
                    record.setMethod(VerificationMethod.MANUAL);
                    record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                            formatHandler.describeUnsupported(fileName, contentType), checkedBy);
                }
                case PDF_DOCUMENT -> {
                    record.setMethod(VerificationMethod.DIGITAL_SIGNATURE);
                    record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                            signatureCheckService.checkSignature(content, fileName).getSummary(), checkedBy);
                }
                case IMAGE_QR_SUPPORTED -> {
                    QrReadResult qr = qrReaderService.readFromBytes(content);
                    if (!qr.isFound()) {
                        record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                                qr.getMessage() + " — manual review required", checkedBy);
                    } else {
                        handleQrPayload(record, qr.getRawContent(), checkedBy);
                    }
                }
            }
        }

        VerificationRecord saved = recordRepository.save(record);
        log.info("Saved verification record id={} doc={} status={}", saved.getId(), documentId, saved.getStatus());
        return VerificationRecordResponse.from(saved);
    }

    private void handleQrPayload(VerificationRecord record, String payload, Long checkedBy) {
        if (payload == null || payload.isBlank()) {
            record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                    "Invalid QR content warning: QR payload is empty — manual review required", checkedBy);
            return;
        }
        String trimmed = payload.trim();
        if (containsControlCharacters(trimmed)) {
            record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                    "Invalid QR content warning: payload contains unexpected control characters — manual review required",
                    checkedBy);
            return;
        }
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("javascript:") || lower.startsWith("data:")
                || lower.startsWith("file:") || lower.startsWith("vbscript:")) {
            record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                    "Invalid QR content warning: unsafe URI scheme blocked (not opened) — manual review required",
                    checkedBy);
            return;
        }
        if (trimmed.length() > 2048) {
            record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                    "Invalid QR content warning: payload exceeds maximum supported length (2048 chars) — manual review required",
                    checkedBy);
            return;
        }
        boolean isUrl = lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("www.") || lower.contains("://");
        if (!isUrl) {
            record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                    "QR decoded plain text payload — manual review required", checkedBy);
            return;
        }
        UrlCheckResult check = urlAllowlistChecker.check(trimmed);
        if (!check.isAllowed()) {
            record.recordOutcome(VerificationStatus.MANUAL_REVIEW_REQUIRED,
                    "QR URL blocked (not opened): " + check.getReason(), checkedBy);
            return;
        }
        record.setSource(check.getMatchedSource());
        record.recordOutcome(VerificationStatus.VERIFICATION_PENDING,
                "QR URL matched active source '" + check.getMatchedSource().getName()
                        + "' — ready for source confirmation", checkedBy);
    }

    private boolean containsControlCharacters(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if ((ch < 0x20 && ch != '\t' && ch != '\n' && ch != '\r') || ch == 0x7F) {
                return true;
            }
        }
        return false;
    }

    private byte[] decodeBase64(String encoded) {
        if (encoded == null || encoded.isBlank()) return new byte[0];
        String clean = encoded.trim();
        if (clean.startsWith("data:") && clean.contains(",")) {
            clean = clean.substring(clean.indexOf(',') + 1);
        }
        try {
            return Base64.getDecoder().decode(clean);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("fileContentBase64 is not valid Base64");
        }
    }

    private void validatePositive(Long value, String name) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(name + " must be a positive number");
        }
    }
}
