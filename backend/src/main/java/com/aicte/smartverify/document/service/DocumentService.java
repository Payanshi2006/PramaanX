package com.aicte.smartverify.document.service;

import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.document.entity.DocumentType;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.exception.DocumentValidationException;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentTypeRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final long DEFAULT_SYSTEM_USER_ID = 1L;
    private static final long DEFAULT_INSTITUTION_ID = 1L;

    private final com.aicte.smartverify.anomaly.service.UploadDuplicateCheck duplicateCheck;
    private final ApplicationRepository applicationRepository;
    private final DocumentRepository documentRepository;
    private final DocumentTypeRepository documentTypeRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final FileValidationService fileValidationService;
    private final StorageKeyGenerator storageKeyGenerator;
    private final LocalStorageService localStorageService;

    @Transactional
    public DocumentResponseDto upload(
            MultipartFile file,
            Long applicationId,
            String documentTypeCode,
            Long institutionId,
            Long uploadedBy
    ) {
        if (applicationId == null || applicationId <= 0) {
            throw new DocumentValidationException(HttpStatus.BAD_REQUEST, "Valid applicationId is required");
        }
        if (!applicationRepository.existsById(applicationId)) {
            throw new ResourceNotFoundException("Application", "id", applicationId);
        }
        if (documentTypeCode == null || documentTypeCode.isBlank()) {
            throw new DocumentValidationException(HttpStatus.BAD_REQUEST, "documentTypeCode is required");
        }

        String normalizedCode = documentTypeCode.trim().toUpperCase(Locale.ROOT);
        DocumentType documentType = documentTypeRepository.findByCodeAndActiveTrue(normalizedCode)
                .orElseThrow(() -> new DocumentValidationException(
                        HttpStatus.BAD_REQUEST,
                        "Unknown or inactive documentTypeCode: " + normalizedCode
                ));

        FileValidationService.ValidatedFile validated = fileValidationService.validate(file, documentType);
        String storageKey = storageKeyGenerator.generateStorageKey(validated.mimeType());
        String originalFilename = storageKeyGenerator.sanitizeOriginalFilename(file.getOriginalFilename());

        LocalStorageService.StoredFile storedFile;
        try (InputStream inputStream = file.getInputStream()) {
            storedFile = localStorageService.store(inputStream, storageKey);
        } catch (IOException ex) {
            throw new DocumentValidationException(HttpStatus.BAD_REQUEST, "Failed to read uploaded file stream");
        }

        if (storedFile.sha256Digest() == null || storedFile.sha256Digest().length != 32) {
            localStorageService.deleteIfExists(storedFile.storageKey());
            throw new DocumentValidationException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to compute SHA-256 hash for uploaded file");
        }

        long resolvedInstitutionId = institutionId != null && institutionId > 0 ? institutionId : DEFAULT_INSTITUTION_ID;
        long resolvedUploadedBy = uploadedBy != null && uploadedBy > 0 ? uploadedBy : DEFAULT_SYSTEM_USER_ID;

        try {
            Document document = documentRepository
                    .findByApplicationIdAndDocumentTypeCode(applicationId, normalizedCode)
                    .map(existing -> updateExistingDocument(
                            existing,
                            originalFilename,
                            storedFile,
                            validated.mimeType(),
                            resolvedUploadedBy
                    ))
                    .orElseGet(() -> Document.builder()
                            .applicationId(applicationId)
                            .institutionId(resolvedInstitutionId)
                            .documentType(documentType)
                            .uploadedBy(resolvedUploadedBy)
                            .originalFilename(originalFilename)
                            .storageKey(storedFile.storageKey())
                            .mimeType(validated.mimeType())
                            .fileSizeBytes(storedFile.fileSizeBytes())
                            .sha256Digest(storedFile.sha256Digest())
                            .status(DocumentStatus.UPLOADED)
                            .currentVersion(1)
                            .build());

            Document savedDocument = documentRepository.save(document);

            DocumentVersion version = DocumentVersion.builder()
                    .document(savedDocument)
                    .versionNumber(savedDocument.getCurrentVersion())
                    .originalFilename(savedDocument.getOriginalFilename())
                    .storageKey(savedDocument.getStorageKey())
                    .mimeType(savedDocument.getMimeType())
                    .fileSizeBytes(savedDocument.getFileSizeBytes())
                    .sha256Digest(savedDocument.getSha256Digest())
                    .uploadedBy(savedDocument.getUploadedBy())
                    .build();
            documentVersionRepository.save(version);
            duplicateCheck.register(version);

            return DocumentResponseDto.fromEntity(savedDocument);
        } catch (RuntimeException ex) {
            localStorageService.deleteIfExists(storedFile.storageKey());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public DocumentResponseDto getById(Long id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", id));
        return DocumentResponseDto.fromEntity(document);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponseDto> getByApplicationId(Long applicationId) {
        return documentRepository.findByApplicationIdOrderByCreatedAtDesc(applicationId)
                .stream()
                .map(DocumentResponseDto::fromEntity)
                .toList();
    }

    private Document updateExistingDocument(
            Document existing,
            String originalFilename,
            LocalStorageService.StoredFile storedFile,
            String mimeType,
            Long uploadedBy
    ) {
        existing.setOriginalFilename(originalFilename);
        existing.setStorageKey(storedFile.storageKey());
        existing.setMimeType(mimeType);
        existing.setFileSizeBytes(storedFile.fileSizeBytes());
        existing.setSha256Digest(storedFile.sha256Digest());
        existing.setUploadedBy(uploadedBy);
        existing.setStatus(DocumentStatus.UPLOADED);
        existing.setCurrentVersion(existing.getCurrentVersion() + 1);
        return existing;
    }
}
