package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.exception.DocumentValidationException;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.extraction.dto.DocumentProcessingStatusDto;
import com.aicte.smartverify.extraction.dto.ExtractedDataResponse;
import com.aicte.smartverify.extraction.dto.ParsedFields;
import com.aicte.smartverify.extraction.dto.UpdateExtractedDataRequest;
import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.entity.ExtractionMethod;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Runs extraction, parses structured key fields, and flags unreadable scans. No transaction is held open during OCR. */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentExtractionService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final ExtractedDataRepository extractedDataRepository;
    private final LocalStorageService storageService;
    private final TextExtractionService textExtractionService;
    private final ScannedPdfDetector scanDetector;
    private final FieldParserService fieldParserService;
    private final ConfidenceScoreCalculator confidenceScoreCalculator;
    private final UnreadableScanFlagger unreadableScanFlagger;
    private final DocumentAccessGuard accessGuard;
    private final AuditService auditService;

    public ExtractedDataResponse reExtract(Long documentId, Authentication authentication) {
        log.info("Re-extraction requested for document {}", documentId);
        return extract(documentId, authentication);
    }

    public ExtractedDataResponse extract(Long documentId, Authentication authentication) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", documentId));
        accessGuard.requireAccess(document, authentication);

        Integer version = document.getCurrentVersion();
        documentRepository.updateStatus(documentId, version, DocumentStatus.PROCESSING);

        ExtractedData data = ExtractedData.builder()
                .documentId(documentId)
                .documentVersionId(versionRepository
                        .findByDocumentIdAndVersionNumber(documentId, version)
                        .map(DocumentVersion::getId)
                        .orElse(null))
                .build();
        DocumentStatus finalStatus = DocumentStatus.EXTRACTED;
        try {
            ExtractionResult result = textExtractionService.extract(
                    storageService.resolveSafePath(document.getStorageKey()), document.getMimeType());
            data.setExtractionMethod(result.method());
            data.setExtractionStatus(ExtractionStatus.COMPLETED);
            data.setPageCount(result.pageCount() > 0 ? result.pageCount() : null);
            data.setRawText(result.text());
            data.setOriginalRawText(result.text());

            ParsedFields parsed = fieldParserService.parse(result.text());
            data.setInstitutionName(parsed.institutionName());
            data.setCertificateNumber(parsed.certificateNumber());
            data.setIssueDate(parsed.issueDate());
            data.setExpiryDate(parsed.expiryDate());
            data.setAddress(parsed.address());
            data.setConfidenceScore(parsed.confidenceScore());
            data.setLowConfidence(parsed.lowConfidence());

            boolean scannerMarkedScanned = scanDetector.isScanned(result.text());
            UnreadableScanFlagger.FlagResult readability =
                    unreadableScanFlagger.evaluate(result.text(), parsed, scannerMarkedScanned);
            data.setReadable(readability.readable());
            data.setUnreadableReason(readability.readable() ? null : readability.summary());
        } catch (RuntimeException ex) {
            log.warn("Extraction failed for document {}", documentId, ex);
            // The method column is required, so record the one the file type starts with.
            data.setExtractionMethod("application/pdf".equals(document.getMimeType())
                    ? ExtractionMethod.PDFBOX : ExtractionMethod.TESSERACT);
            data.setExtractionStatus(ExtractionStatus.FAILED);
            data.setConfidenceScore(0.0);
            data.setLowConfidence(true);
            data.setErrorMessage(ex instanceof ExtractionException
                    ? ex.getMessage() : "Unexpected extraction error");
            finalStatus = DocumentStatus.FAILED;
        }
        data.setExtractedAt(Instant.now());
        ExtractedData saved = extractedDataRepository.save(data);
        documentRepository.updateStatus(documentId, version, finalStatus);
        return ExtractedDataResponse.from(saved);
    }

    @Transactional
    public ExtractedDataResponse updateExtractedData(
            Long documentId, UpdateExtractedDataRequest request, Authentication authentication) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", documentId));
        accessGuard.requireAccess(document, authentication);

        ExtractedData data = extractedDataRepository
                .findFirstByDocumentIdOrderByCreatedAtDescIdDesc(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("ExtractedData", "documentId", documentId));

        if (request.issueDate() != null && request.expiryDate() != null
                && request.expiryDate().isBefore(request.issueDate())) {
            throw new DocumentValidationException(
                    HttpStatus.BAD_REQUEST, "Expiry date cannot be earlier than issue date");
        }

        List<String> changes = new ArrayList<>();
        if (request.institutionName() != null) {
            String next = blankToNull(request.institutionName());
            recordChange(changes, "institutionName", data.getInstitutionName(), next);
            data.setInstitutionName(next);
        }
        if (request.certificateNumber() != null) {
            String next = blankToNull(request.certificateNumber());
            recordChange(changes, "certificateNumber", data.getCertificateNumber(), next);
            data.setCertificateNumber(next);
        }
        if (request.issueDate() != null) {
            recordChange(changes, "issueDate", data.getIssueDate(), request.issueDate());
            data.setIssueDate(request.issueDate());
        }
        if (request.expiryDate() != null) {
            recordChange(changes, "expiryDate", data.getExpiryDate(), request.expiryDate());
            data.setExpiryDate(request.expiryDate());
        }
        if (request.address() != null) {
            String next = blankToNull(request.address());
            recordChange(changes, "address", data.getAddress(), next);
            data.setAddress(next);
        }
        if (request.rawText() != null) {
            if (data.getOriginalRawText() == null) {
                data.setOriginalRawText(data.getRawText());
            }
            if (!Objects.equals(data.getRawText(), request.rawText())) {
                changes.add("rawText updated");
            }
            data.setRawText(request.rawText());
        }

        data.setManuallyEdited(true);
        data.setEditedBy(authentication != null ? authentication.getName() : "system");
        data.setEditedAt(Instant.now());
        double recalculated = confidenceScoreCalculator.calculate(
                data.getRawText(),
                data.getInstitutionName(),
                data.getCertificateNumber(),
                data.getIssueDate(),
                data.getExpiryDate(),
                data.getAddress()
        );
        data.setConfidenceScore(recalculated);
        data.setLowConfidence(confidenceScoreCalculator.isLowConfidence(recalculated));
        if (data.getIssueDate() != null && data.getExpiryDate() != null
                && !data.getExpiryDate().isBefore(data.getIssueDate())) {
            data.setReadable(true);
            data.setUnreadableReason(null);
        }

        ExtractedData saved = extractedDataRepository.save(data);
        if (!changes.isEmpty() && authentication != null) {
            String summary = buildEditSummary(document, changes);
            auditService.log(document.getApplicationId(), AuditAction.EXTRACTED_FIELD_EDITED, summary, authentication);
        }
        return ExtractedDataResponse.from(saved);
    }

    private void recordChange(List<String> changes, String field, Object previous, Object next) {
        if (!Objects.equals(previous, next)) {
            changes.add(field + ": '" + formatAuditValue(previous) + "' -> '" + formatAuditValue(next) + "'");
        }
    }

    private String formatAuditValue(Object value) {
        if (value == null) {
            return "(empty)";
        }
        String text = value.toString().replaceAll("\\s+", " ").trim();
        return text.length() > 60 ? text.substring(0, 57) + "..." : text;
    }

    private String buildEditSummary(Document document, List<String> changes) {
        String prefix = "Edited extracted fields for " + document.getOriginalFilename() + " (#" + document.getId() + "): ";
        String combined = prefix + String.join("; ", changes);
        return combined.length() > 500 ? combined.substring(0, 497) + "..." : combined;
    }

    @Transactional(readOnly = true)
    public DocumentProcessingStatusDto getProcessingStatus(Long documentId, Authentication authentication) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", documentId));
        accessGuard.requireAccess(document, authentication);

        ExtractedData latest = extractedDataRepository
                .findFirstByDocumentIdOrderByCreatedAtDescIdDesc(documentId)
                .orElse(null);
        return DocumentProcessingStatusDto.from(document, latest);
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
