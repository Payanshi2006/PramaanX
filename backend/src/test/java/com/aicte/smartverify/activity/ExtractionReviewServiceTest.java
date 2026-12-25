package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.service.*;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.document.entity.*;
import com.aicte.smartverify.document.repository.*;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import com.aicte.smartverify.extraction.entity.*;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ExtractionReviewServiceTest {
    @Mock WorkspaceAccess access;
    @Mock DocumentAccessGuard documentAccess;
    @Mock DocumentRepository documents;
    @Mock DocumentVersionRepository versions;
    @Mock ExtractedDataRepository extractions;
    @Mock Authentication auth;
    ExtractionReviewService service;
    User user = User.builder().id(1L).build();
    Document document;
    @BeforeEach void setup() {
        service = new ExtractionReviewService(access, documentAccess, documents, versions, extractions);
        document = Document.builder().id(3L).applicationId(7L).currentVersion(2).originalFilename("noc.pdf").build();
        when(access.currentUser(auth)).thenReturn(user);
    }
    @Test void applicationAccessIsRequiredBeforeReadingDocumentsOrText() {
        when(access.requireApplication(7L,user)).thenThrow(new AccessDeniedException("Denied"));
        assertThatThrownBy(() -> service.list(7L,auth)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(documents,versions,extractions);
    }
    @Test void hiddenDocumentsDoNotExposeTheirExtraction() {
        when(documents.findByApplicationIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(document));
        assertThat(service.list(7L,auth)).isEmpty();
        verifyNoInteractions(extractions,versions);
    }
    @Test void currentExtractionCarriesTheSavedTextWithoutMutatingIt() {
        when(documents.findByApplicationIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(document));
        when(documentAccess.canAccess(document,auth)).thenReturn(true);
        when(versions.findByDocumentIdAndVersionNumber(3L,2)).thenReturn(Optional.of(DocumentVersion.builder().id(8L).build()));
        var extraction = ExtractedData.builder().id(9L).documentId(3L).documentVersionId(8L)
                .rawText("Original OCR text").readable(true).extractionStatus(ExtractionStatus.COMPLETED).build();
        when(extractions.findFirstByDocumentIdOrderByCreatedAtDescIdDesc(3L)).thenReturn(Optional.of(extraction));
        var row = service.list(7L,auth).getFirst();
        assertThat(row.currentVersion()).isTrue();
        assertThat(row.extraction().rawText()).isEqualTo("Original OCR text");
        verify(extractions,never()).save(any());
    }
    @Test void oldVersionIsMarkedStaleRatherThanPresentedAsCurrent() {
        when(documents.findByApplicationIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(document));
        when(documentAccess.canAccess(document,auth)).thenReturn(true);
        when(versions.findByDocumentIdAndVersionNumber(3L,2)).thenReturn(Optional.of(DocumentVersion.builder().id(8L).build()));
        when(extractions.findFirstByDocumentIdOrderByCreatedAtDescIdDesc(3L)).thenReturn(Optional.of(ExtractedData.builder().documentId(3L).documentVersionId(4L).build()));
        assertThat(service.list(7L,auth).getFirst().currentVersion()).isFalse();
    }
    @Test void missingExtractionStaysNullAndUnknownVersionsStayUnconfirmed() {
        when(documents.findByApplicationIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(document));
        when(documentAccess.canAccess(document,auth)).thenReturn(true);
        var row = service.list(7L,auth).getFirst();
        assertThat(row.extraction()).isNull();
        assertThat(row.currentVersion()).isFalse();
    }
    @Test void currentVersionExtractionWinsOverALateResultFromAnOlderFile() {
        when(documents.findByApplicationIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(document));
        when(documentAccess.canAccess(document,auth)).thenReturn(true);
        when(versions.findByDocumentIdAndVersionNumber(3L,2)).thenReturn(Optional.of(DocumentVersion.builder().id(8L).build()));
        when(extractions.findFirstByDocumentIdAndDocumentVersionIdOrderByCreatedAtDescIdDesc(3L,8L))
                .thenReturn(Optional.of(ExtractedData.builder().id(10L).documentId(3L).documentVersionId(8L)
                        .rawText("Current version text").readable(true).extractionStatus(ExtractionStatus.COMPLETED).build()));
        var row = service.list(7L,auth).getFirst();
        assertThat(row.currentVersion()).isTrue();
        assertThat(row.extraction().rawText()).isEqualTo("Current version text");
        verify(extractions,never()).findFirstByDocumentIdOrderByCreatedAtDescIdDesc(anyLong());
    }
}
