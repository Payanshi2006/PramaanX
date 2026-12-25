package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.notification.entity.Notification;
import com.aicte.smartverify.notification.repository.NotificationRepository;
import com.aicte.smartverify.notification.service.NotificationService;
import java.time.Instant;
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
class NotificationServiceTest {
    @Mock NotificationRepository rows;
    @Mock WorkspaceAccess access;
    @Mock Authentication auth;
    NotificationService service;
    @BeforeEach void setup() { service = new NotificationService(rows, access); }
    @Test void foreignOrMissingIdsRejectTheEntireBatchBeforeAnyWrite() {
        when(access.currentUser(auth)).thenReturn(User.builder().id(1L).build());
        var own = Notification.builder().id(2L).recipientId(1L).build();
        when(rows.findByIdInAndRecipientId(new LinkedHashSet<>(List.of(2L, 3L)), 1L)).thenReturn(List.of(own));
        assertThatThrownBy(() -> service.markRead(List.of(2L, 3L), auth)).isInstanceOf(AccessDeniedException.class);
        assertThat(own.getReadAt()).isNull();
        verify(rows, never()).saveAll(any());
    }
    @Test void repeatedIdsAreDeduplicatedAndPreviouslyReadTimestampsStayUnchanged() {
        when(access.currentUser(auth)).thenReturn(User.builder().id(1L).build());
        var oldTime = Instant.parse("2026-01-01T00:00:00Z");
        var row = Notification.builder().id(2L).recipientId(1L).readAt(oldTime).build();
        when(rows.findByIdInAndRecipientId(new LinkedHashSet<>(List.of(2L)), 1L)).thenReturn(List.of(row));
        assertThat(service.markRead(List.of(2L, 2L), auth)).isZero();
        assertThat(row.getReadAt()).isEqualTo(oldTime);
    }
    @Test void unreadRowGetsAServerTimestamp() {
        when(access.currentUser(auth)).thenReturn(User.builder().id(1L).build());
        var row = Notification.builder().id(2L).recipientId(1L).build();
        when(rows.findByIdInAndRecipientId(new LinkedHashSet<>(List.of(2L)), 1L)).thenReturn(List.of(row));
        service.markRead(List.of(2L), auth);
        assertThat(row.getReadAt()).isNotNull();
    }
    @Test void invalidBatchSizesAndIdsNeverReachPersistence() {
        assertThatThrownBy(() -> service.markRead(List.of(), auth)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.markRead(List.of(-1L), auth)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.markRead(Collections.nCopies(101, 1L), auth)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(rows, access);
    }
}
