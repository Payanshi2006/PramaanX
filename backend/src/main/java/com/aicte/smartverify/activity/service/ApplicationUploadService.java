package com.aicte.smartverify.activity.service;

import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.service.*;
import com.aicte.smartverify.notification.service.NotificationService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;

@Service @RequiredArgsConstructor
public class ApplicationUploadService {
    private final WorkspaceAccess access;
    private final DocumentAccessGuard documentAccess;
    private final DocumentRepository documents;
    private final DocumentService uploadService;
    private final LocalStorageService storage;
    private final AuditService audit;
    private final NotificationService notifications;

    @Transactional
    public DocumentResponseDto upload(Long applicationId, MultipartFile file, String type, Authentication auth) {
        var actor = access.currentUser(auth);
        var application = access.requireApplication(applicationId, actor);
        if (type == null || type.isBlank()) throw new IllegalArgumentException("Document type is required");
        String code = type.trim().toUpperCase(Locale.ROOT);
        if (code.length() > 50) throw new IllegalArgumentException("Document type code must not exceed 50 characters");
        var previous = documents.findByApplicationIdAndDocumentTypeCode(applicationId, code);
        previous.ifPresent(document -> documentAccess.requireAccess(document, auth));
        var saved = uploadService.upload(file, applicationId, code, application.getInstitution().getId(), actor.getId());
        // M2 creates a file before DB commit. Clean this new file if a later audit/notification write rolls back.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            documents.findById(saved.getId()).ifPresent(document -> {
                String key = document.getStorageKey();
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) storage.deleteIfExists(key);
                    }
                });
            });
        }
        var action = previous.isPresent() ? AuditAction.DOCUMENT_REPLACED : AuditAction.DOCUMENT_UPLOADED;
        String summary = "Uploaded " + code + " (version " + saved.getCurrentVersion() + ")";
        audit.log(applicationId, action, summary, auth);
        notifications.notifyUser(actor.getId(), applicationId, "Document uploaded", summary);
        return saved;
    }
}
