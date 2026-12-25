package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.audit.entity.*;
import com.aicte.smartverify.audit.repository.AuditLogRepository;
import com.aicte.smartverify.audit.service.*;
import com.aicte.smartverify.auth.entity.User;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {
    @Mock AuditLogRepository logs;
    @Mock WorkspaceAccess access;
    @Mock Authentication auth;
    @Test void logCapturesServerActorAndTrimsSummary() {
        var actor = User.builder().id(4L).fullName("Reviewer").build();
        when(access.currentUser(auth)).thenReturn(actor);
        when(logs.save(any())).thenAnswer(call -> call.getArgument(0));
        var row = new AuditService(logs, access).log(7L, AuditAction.DOCUMENT_UPLOADED, " Uploaded NOC ", auth);
        assertThat(row.getActorUserId()).isEqualTo(4L);
        assertThat(row.getActorName()).isEqualTo("Reviewer");
        assertThat(row.getSummary()).isEqualTo("Uploaded NOC");
        verify(access).requireApplication(7L, actor);
    }
    @Test void forbiddenHistoryNeverQueriesAuditRows() {
        var actor = User.builder().id(1L).build();
        when(access.currentUser(auth)).thenReturn(actor);
        when(access.requireApplication(7L, actor)).thenThrow(new AccessDeniedException("Denied"));
        assertThatThrownBy(() -> new AuditQueryService(logs, access).list(7L, 0, 20, auth)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(logs);
    }
    @Test void historyIsPagedAndDoesNotExposeEntities() {
        when(access.currentUser(auth)).thenReturn(User.builder().id(1L).build());
        when(logs.findByApplicationIdOrderByCreatedAtDescIdDesc(7L, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(AuditLog.builder().id(8L).applicationId(7L).action(AuditAction.DOCUMENT_UPLOADED).build()), PageRequest.of(0,20), 1));
        var result = new AuditQueryService(logs, access).list(7L, 0, 20, auth);
        assertThat(result.content().getFirst().id()).isEqualTo(8L);
        assertThat(result.hasNext()).isFalse();
        assertThatThrownBy(() -> new AuditQueryService(logs, access).list(7L, -1, 20, auth)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuditQueryService(logs, access).list(7L, 0, 101, auth)).isInstanceOf(IllegalArgumentException.class);
    }
}
