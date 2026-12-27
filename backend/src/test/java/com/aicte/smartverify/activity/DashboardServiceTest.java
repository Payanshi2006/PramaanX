package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.application.entity.*;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.dashboard.service.DashboardService;
import com.aicte.smartverify.document.entity.*;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.notification.repository.NotificationRepository;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {
    @Mock WorkspaceAccess access;
    @Mock DocumentRepository docs;
    @Mock NotificationRepository notifications;
    @Mock Authentication auth;
    @Test void summaryUsesOnlyVisibleApplicationsAndReadableDocuments() {
        var user = User.builder().id(1L).build();
        when(access.currentUser(auth)).thenReturn(user);
        when(access.visibleApplications(user)).thenReturn(List.of(Application.builder().id(7L).status(ApplicationStatus.DRAFT).build()));
        when(docs.findByApplicationIdIn(List.of(7L))).thenReturn(List.of(
                Document.builder().uploadedBy(1L).status(DocumentStatus.UPLOADED).build(),
                Document.builder().uploadedBy(2L).status(DocumentStatus.EXTRACTED).build()));
        when(notifications.countByRecipientIdAndReadAtIsNull(1L)).thenReturn(3L);
        var result = new DashboardService(access, docs, notifications).summary(auth);
        assertThat(result.applications()).isEqualTo(1);
        assertThat(result.documents()).isEqualTo(1);
        assertThat(result.unreadNotifications()).isEqualTo(3);
        assertThat(result.applicationStatusCounts()).containsEntry("DRAFT", 1L).containsEntry("APPROVED", 0L);
        assertThat(result.documentStatusCounts()).containsEntry("EXTRACTED", 0L);
    }
    @Test void reviewerTotalsMatchRepositoryRecordsAcrossAllStatuses() {
        var user = User.builder().id(8L).build();
        when(access.currentUser(auth)).thenReturn(user);
        when(access.isReviewer(user)).thenReturn(true);
        var apps = java.util.Arrays.stream(ApplicationStatus.values()).map(status -> Application.builder().id((long)status.ordinal()+1).status(status).build()).toList();
        when(access.visibleApplications(user)).thenReturn(apps);
        var ids = apps.stream().map(Application::getId).toList();
        var records = java.util.Arrays.stream(DocumentStatus.values()).map(status -> Document.builder().uploadedBy(99L).status(status).build()).toList();
        when(docs.findByApplicationIdIn(ids)).thenReturn(records);
        var result = new DashboardService(access, docs, notifications).summary(auth);
        assertThat(result.applications()).isEqualTo(apps.size());
        assertThat(result.documents()).isEqualTo(records.size());
        assertThat(result.applicationStatusCounts().values().stream().mapToLong(Long::longValue).sum()).isEqualTo(apps.size());
        assertThat(result.documentStatusCounts().values().stream().mapToLong(Long::longValue).sum()).isEqualTo(records.size());
        result.applicationStatusCounts().values().forEach(count -> assertThat(count).isEqualTo(1));
    }
    @Test void emptyWorkspaceReturnsRealZerosWithoutQueryingDocuments() {
        var user = User.builder().id(1L).build();
        when(access.currentUser(auth)).thenReturn(user);
        when(access.visibleApplications(user)).thenReturn(List.of());
        var result = new DashboardService(access, docs, notifications).summary(auth);
        assertThat(result.applications()).isZero();
        assertThat(result.documents()).isZero();
        verifyNoInteractions(docs);
    }
}
