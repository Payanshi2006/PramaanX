package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.extraction.dto.ExtractedDataResponse;
import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.entity.ExtractionMethod;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Runs extraction and saves the raw text. No transaction is held open during OCR. */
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
    private final DocumentAccessGuard accessGuard;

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
            data.setReadable(!scanDetector.isScanned(result.text()));
        } catch (RuntimeException ex) {
            log.warn("Extraction failed for document {}", documentId, ex);
            // The method column is required, so record the one the file type starts with.
            data.setExtractionMethod("application/pdf".equals(document.getMimeType())
                    ? ExtractionMethod.PDFBOX : ExtractionMethod.TESSERACT);
            data.setExtractionStatus(ExtractionStatus.FAILED);
            data.setErrorMessage(ex instanceof ExtractionException
                    ? ex.getMessage() : "Unexpected extraction error");
            finalStatus = DocumentStatus.FAILED;
        }
        data.setExtractedAt(Instant.now());
        ExtractedData saved = extractedDataRepository.save(data);
        documentRepository.updateStatus(documentId, version, finalStatus);
        return ExtractedDataResponse.from(saved);
    }
}
