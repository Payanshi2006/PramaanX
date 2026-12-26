package com.aicte.smartverify.document;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.document.entity.DocumentType;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentTypeRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.document.service.DocumentService;
import com.aicte.smartverify.document.service.FileValidationService;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.document.service.StorageKeyGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {
    @Mock
    private com.aicte.smartverify.application.repository.ApplicationRepository applicationRepository;

    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private DocumentTypeRepository documentTypeRepository;
    @Mock
    private DocumentVersionRepository documentVersionRepository;
    @Mock
    private FileValidationService fileValidationService;
    @Mock
    private StorageKeyGenerator storageKeyGenerator;
    @Mock
    private LocalStorageService localStorageService;

    @Mock
    private com.aicte.smartverify.anomaly.service.UploadDuplicateCheck duplicateCheck;

    @InjectMocks
    private DocumentService documentService;

    @Test
    void uploadStoresFilePersistsDocumentAndCreatesInitialVersion() {
        when(applicationRepository.existsById(12L)).thenReturn(true);
        byte[] content = "%PDF-1.7\ntest".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile("file", "noc.pdf", "application/pdf", content);
        DocumentType docType = DocumentType.builder().id(1L).code("FIRE_NOC").name("Fire NOC").build();
        byte[] digest = new byte[32];

        when(documentTypeRepository.findByCodeAndActiveTrue("FIRE_NOC")).thenReturn(Optional.of(docType));
        when(fileValidationService.validate(file, docType))
                .thenReturn(new FileValidationService.ValidatedFile("application/pdf", content.length));
        when(storageKeyGenerator.generateStorageKey("application/pdf")).thenReturn("2026/12/uuid.pdf");
        when(storageKeyGenerator.sanitizeOriginalFilename("noc.pdf")).thenReturn("noc.pdf");
        when(localStorageService.store(any(), eq("2026/12/uuid.pdf")))
                .thenReturn(new LocalStorageService.StoredFile("2026/12/uuid.pdf", content.length, digest));
        when(documentRepository.findByApplicationIdAndDocumentTypeCode(12L, "FIRE_NOC"))
                .thenReturn(Optional.empty());
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> {
            Document d = inv.getArgument(0);
            d.setId(101L);
            return d;
        });

        DocumentResponseDto result = documentService.upload(file, 12L, "fire_noc", 5L, 9L);

        assertEquals(101L, result.getId());
        assertEquals(12L, result.getApplicationId());
        assertEquals("FIRE_NOC", result.getDocumentTypeCode());
        assertEquals(DocumentStatus.UPLOADED, result.getStatus());
        assertEquals(1, result.getCurrentVersion());

        ArgumentCaptor<DocumentVersion> versionCaptor = ArgumentCaptor.forClass(DocumentVersion.class);
        verify(documentVersionRepository).save(versionCaptor.capture());
        verify(duplicateCheck).register(versionCaptor.getValue());
        assertEquals(1, versionCaptor.getValue().getVersionNumber());
        assertEquals("2026/12/uuid.pdf", versionCaptor.getValue().getStorageKey());
    }

    @Test
    void getByIdThrowsResourceNotFoundWhenMissing() {
        when(documentRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> documentService.getById(999L));
    }
}
