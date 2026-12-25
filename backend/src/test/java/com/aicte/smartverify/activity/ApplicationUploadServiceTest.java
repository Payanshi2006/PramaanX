package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.service.*;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.service.*;
import com.aicte.smartverify.notification.service.NotificationService;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ApplicationUploadServiceTest {
    @Mock WorkspaceAccess access;
    @Mock DocumentAccessGuard guard;
    @Mock DocumentRepository docs;
    @Mock DocumentService uploads;
    @Mock LocalStorageService storage;
    @Mock AuditService audit;
    @Mock NotificationService notifications;
    @Mock Authentication auth;
    ApplicationUploadService service;
    User actor;
    MockMultipartFile file = new MockMultipartFile("file", "noc.pdf", "application/pdf", new byte[]{1});
    @BeforeEach void setup() {
        service = new ApplicationUploadService(access, guard, docs, uploads, storage, audit, notifications);
        actor = User.builder().id(4L).build();
        when(access.currentUser(auth)).thenReturn(actor);
    }
    void allowUpload() {
        when(access.requireApplication(7L, actor)).thenReturn(Application.builder().id(7L).institution(Institution.builder().id(9L).build()).build());
        when(uploads.upload(file, 7L, "NOC", 9L, 4L)).thenReturn(DocumentResponseDto.builder().id(2L).currentVersion(1).build());
    }
    @Test void unauthorizedApplicationNeverWritesAFileOrAudit() {
        when(access.requireApplication(7L, actor)).thenThrow(new AccessDeniedException("Denied"));
        assertThatThrownBy(() -> service.upload(7L, file, "NOC", auth)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(uploads, audit, notifications);
    }
    @Test void actorAndInstitutionComeFromServerAndSuccessCreatesActivity() {
        allowUpload();
        service.upload(7L, file, " noc ", auth);
        verify(uploads).upload(file, 7L, "NOC", 9L, 4L);
        verify(audit).log(7L, AuditAction.DOCUMENT_UPLOADED, "Uploaded NOC (version 1)", auth);
        verify(notifications).notifyUser(4L, 7L, "Document uploaded", "Uploaded NOC (version 1)");
    }
    @Test void replacementCannotOverwriteSomeoneElsesDocument() {
        when(access.requireApplication(7L, actor)).thenReturn(Application.builder().id(7L).build());
        var existing = Document.builder().id(2L).build();
        when(docs.findByApplicationIdAndDocumentTypeCode(7L, "NOC")).thenReturn(Optional.of(existing));
        doThrow(new AccessDeniedException("Denied")).when(guard).requireAccess(existing, auth);
        assertThatThrownBy(() -> service.upload(7L, file, "NOC", auth)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(uploads, audit, notifications);
    }
    @Test void failedUploadCreatesNeitherAuditNorNotification() {
        when(access.requireApplication(7L, actor)).thenReturn(Application.builder().id(7L).institution(Institution.builder().id(9L).build()).build());
        when(uploads.upload(file, 7L, "NOC", 9L, 4L)).thenThrow(new IllegalArgumentException("Invalid file"));
        assertThatThrownBy(() -> service.upload(7L, file, "NOC", auth)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(audit, notifications);
    }
    @Test void databaseRollbackCleansOnlyTheNewlyStoredFile() {
        allowUpload();
        when(docs.findById(2L)).thenReturn(Optional.of(Document.builder().storageKey("new-file.pdf").build()));
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.upload(7L, file, "NOC", auth);
            var callbacks = TransactionSynchronizationManager.getSynchronizations();
            assertThat(callbacks).hasSize(1);
            callbacks.getFirst().afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            verify(storage).deleteIfExists("new-file.pdf");
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
    }
    @Test void committedOrUnknownTransactionOutcomeNeverDeletesTheStoredFile() {
        allowUpload();
        when(docs.findById(2L)).thenReturn(Optional.of(Document.builder().storageKey("new-file.pdf").build()));
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.upload(7L, file, "NOC", auth);
            var callback = TransactionSynchronizationManager.getSynchronizations().getFirst();
            callback.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
            callback.afterCompletion(TransactionSynchronization.STATUS_UNKNOWN);
            verifyNoInteractions(storage);
        } finally { TransactionSynchronizationManager.clearSynchronization(); }
    }
}
