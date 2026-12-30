package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.extraction.dto.ExtractedDataResponse;
import com.aicte.smartverify.extraction.dto.UpdateExtractedDataRequest;
import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.entity.ExtractionMethod;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExtractionCorrectionAuditTest {

    @Test
    void manualCorrectionPreservesOriginalOcrTextAndLogsAuditEvent() {
        DocumentRepository documentRepository = mock(DocumentRepository.class);
        DocumentVersionRepository versionRepository = mock(DocumentVersionRepository.class);
        ExtractedDataRepository extractedDataRepository = mock(ExtractedDataRepository.class);
        LocalStorageService storageService = mock(LocalStorageService.class);
        TextExtractionService textExtractionService = mock(TextExtractionService.class);
        ScannedPdfDetector scanDetector = mock(ScannedPdfDetector.class);
        FieldParserService fieldParserService = mock(FieldParserService.class);
        ConfidenceScoreCalculator confidenceScoreCalculator = new ConfidenceScoreCalculator(new DateParserUtil());
        UnreadableScanFlagger unreadableScanFlagger = new UnreadableScanFlagger();
        DocumentAccessGuard accessGuard = mock(DocumentAccessGuard.class);
        AuditService auditService = mock(AuditService.class);

        DocumentExtractionService service = new DocumentExtractionService(
                documentRepository,
                versionRepository,
                extractedDataRepository,
                storageService,
                textExtractionService,
                scanDetector,
                fieldParserService,
                confidenceScoreCalculator,
                unreadableScanFlagger,
                accessGuard,
                auditService
        );

        Document doc = Document.builder()
                .id(12L)
                .applicationId(5L)
                .originalFilename("inst001_fire_noc_blurry_scan.png")
                .mimeType("image/png")
                .build();

        ExtractedData existing = ExtractedData.builder()
                .id(99L)
                .documentId(12L)
                .extractionMethod(ExtractionMethod.TESSERACT)
                .extractionStatus(ExtractionStatus.COMPLETED)
                .rawText("BLURRY OCR OUTPUT")
                .originalRawText("BLURRY OCR OUTPUT")
                .readable(false)
                .unreadableReason("Extracted text is too short")
                .build();

        when(documentRepository.findById(12L)).thenReturn(Optional.of(doc));
        when(extractedDataRepository.findFirstByDocumentIdOrderByCreatedAtDescIdDesc(12L))
                .thenReturn(Optional.of(existing));
        when(extractedDataRepository.save(any(ExtractedData.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Authentication auth = new UsernamePasswordAuthenticationToken("officer@smartverify.local", "n/a");
        UpdateExtractedDataRequest request = new UpdateExtractedDataRequest(
                "Apex Institute of Technology",
                "NOC/2026/FIRE-0012",
                LocalDate.of(2026, 1, 15),
                LocalDate.of(2028, 1, 14),
                "Plot 14, Knowledge Park III, Greater Noida",
                "Corrected OCR transcript"
        );

        ExtractedDataResponse response = service.updateExtractedData(12L, request, auth);

        assertEquals("BLURRY OCR OUTPUT", existing.getOriginalRawText());
        assertEquals("Corrected OCR transcript", existing.getRawText());
        assertTrue(response.manuallyEdited());
        assertTrue(response.readable());
        verify(auditService).log(
                eq(5L),
                eq(AuditAction.EXTRACTED_FIELD_EDITED),
                contains("inst001_fire_noc_blurry_scan.png"),
                eq(auth)
        );
    }
}
