package com.aicte.smartverify.document;

import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentTypeRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import com.aicte.smartverify.document.service.DocumentService;
import com.aicte.smartverify.document.service.FileValidationService;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.document.service.StorageKeyGenerator;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import com.aicte.smartverify.extraction.service.ConfidenceScoreCalculator;
import com.aicte.smartverify.extraction.service.DocumentExtractionService;
import com.aicte.smartverify.extraction.service.FieldParserService;
import com.aicte.smartverify.extraction.service.ScannedPdfDetector;
import com.aicte.smartverify.extraction.service.TextExtractionService;
import com.aicte.smartverify.extraction.service.UnreadableScanFlagger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentMissingIdTest {

    @Mock private ApplicationRepository applicationRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private DocumentTypeRepository documentTypeRepository;
    @Mock private DocumentVersionRepository documentVersionRepository;
    @Mock private FileValidationService fileValidationService;
    @Mock private StorageKeyGenerator storageKeyGenerator;
    @Mock private LocalStorageService localStorageService;
    @Mock private com.aicte.smartverify.anomaly.service.UploadDuplicateCheck duplicateCheck;
    @Mock private ExtractedDataRepository extractedDataRepository;
    @Mock private TextExtractionService textExtractionService;
    @Mock private ScannedPdfDetector scanDetector;
    @Mock private FieldParserService fieldParserService;
    @Mock private ConfidenceScoreCalculator confidenceScoreCalculator;
    @Mock private UnreadableScanFlagger unreadableScanFlagger;
    @Mock private DocumentAccessGuard accessGuard;
    @Mock private AuditService auditService;
    @Mock private Authentication authentication;

    @Test
    void missingDocumentIdThrowsResourceNotFoundFor404() {
        DocumentService documentService = new DocumentService(
                duplicateCheck, applicationRepository, documentRepository, documentTypeRepository,
                documentVersionRepository, fileValidationService, storageKeyGenerator, localStorageService);
        DocumentExtractionService extractionService = new DocumentExtractionService(
                documentRepository, documentVersionRepository, extractedDataRepository, localStorageService,
                textExtractionService, scanDetector, fieldParserService, confidenceScoreCalculator,
                unreadableScanFlagger, accessGuard, auditService);

        when(documentRepository.findById(404L)).thenReturn(Optional.empty());

        ResourceNotFoundException docEx = assertThrows(
                ResourceNotFoundException.class, () -> documentService.getById(404L));
        assertEquals("Document not found with id: '404'", docEx.getMessage());

        assertThrows(ResourceNotFoundException.class, () -> extractionService.extract(404L, authentication));
        assertThrows(ResourceNotFoundException.class, () -> extractionService.reExtract(404L, authentication));
        assertThrows(ResourceNotFoundException.class, () -> extractionService.getProcessingStatus(404L, authentication));
    }

    @Test
    void uploadForMissingApplicationIdThrowsResourceNotFoundFor404() {
        DocumentService documentService = new DocumentService(
                duplicateCheck, applicationRepository, documentRepository, documentTypeRepository,
                documentVersionRepository, fileValidationService, storageKeyGenerator, localStorageService);
        when(applicationRepository.existsById(9999L)).thenReturn(false);

        MockMultipartFile file = new MockMultipartFile(
                "file", "noc.pdf", "application/pdf", "%PDF-1.7\ntest".getBytes(StandardCharsets.US_ASCII));

        assertThrows(ResourceNotFoundException.class,
                () -> documentService.upload(file, 9999L, "FIRE_NOC", 1L, 1L));
    }
}
