package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoredDocumentVerificationServiceTest {

    @TempDir Path tempDir;

    @Mock private DocumentRepository documents;
    @Mock private LocalStorageService storage;
    @Mock private WorkspaceAccess access;
    @Mock private VerificationService verificationService;
    @Mock private AuditService auditService;

    @InjectMocks
    private StoredDocumentVerificationService service;

    @Test
    void verifyLogsAuditEntryWithMethodAndStatus() throws Exception {
        Path file = tempDir.resolve("noc.png");
        Files.write(file, new byte[]{1, 2, 3});
        Authentication auth = mock(Authentication.class);
        User user = User.builder().id(4L).fullName("Officer").build();
        Document doc = Document.builder().id(21L).applicationId(7L)
                .originalFilename("noc.png").mimeType("image/png").storageKey("noc.png").build();
        VerificationRecordResponse resp = VerificationRecordResponse.builder()
                .id(88L).applicationId(7L).documentId(21L)
                .method(VerificationMethod.QR).status(VerificationStatus.MANUAL_REVIEW_REQUIRED).build();

        when(access.currentUser(auth)).thenReturn(user);
        when(documents.findById(21L)).thenReturn(Optional.of(doc));
        when(storage.resolveSafePath("noc.png")).thenReturn(file);
        when(verificationService.verifyUploadedFile(
                eq(21L), eq(7L), eq("noc.png"), eq("image/png"), any(), eq(null), eq(4L)))
                .thenReturn(resp);

        VerificationRecordResponse out = service.verify(21L, auth);

        assertThat(out.getId()).isEqualTo(88L);
        verify(auditService).log(eq(7L), eq(AuditAction.VERIFICATION_RUN),
                contains("QR"), eq(auth));
    }
}
