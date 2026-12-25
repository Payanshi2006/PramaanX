package com.aicte.smartverify.notification.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.common.dto.ActivityPage;
import com.aicte.smartverify.notification.dto.*;
import com.aicte.smartverify.notification.entity.Notification;
import com.aicte.smartverify.notification.repository.NotificationRepository;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notifications;
    private final WorkspaceAccess access;

    // For trusted backend workflows only. No endpoint accepts arbitrary recipients.
    @Transactional
    public Notification notifyUser(Long recipientId, Long applicationId, String title, String message) {
        if (recipientId == null || recipientId <= 0 || applicationId == null || applicationId <= 0
                || title == null || title.isBlank() || title.length() > 120
                || message == null || message.isBlank() || message.length() > 500)
            throw new IllegalArgumentException("Valid recipient, application, title and message are required");
        return notifications.save(Notification.builder().recipientId(recipientId).applicationId(applicationId)
                .title(title.strip()).message(message.strip()).build());
    }

    @Transactional(readOnly = true)
    public NotificationInbox inbox(int page, int size, Authentication auth) {
        var request = ActivityPage.request(page, size);
        var user = access.currentUser(auth);
        var result = notifications.findByRecipientIdOrderByCreatedAtDescIdDesc(user.getId(), request).map(NotificationItem::from);
        return new NotificationInbox(ActivityPage.from(result), notifications.countByRecipientIdAndReadAtIsNull(user.getId()));
    }

    @Transactional
    public long markRead(List<Long> ids, Authentication auth) {
        if (ids == null || ids.isEmpty() || ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id <= 0))
            throw new IllegalArgumentException("Provide 1-100 positive notification IDs");
        var user = access.currentUser(auth);
        var unique = new LinkedHashSet<>(ids);
        var rows = notifications.findByIdInAndRecipientId(unique, user.getId());
        if (rows.size() != unique.size()) throw new AccessDeniedException("Notification access denied");
        var now = Instant.now();
        rows.stream().filter(row -> row.getReadAt() == null).forEach(row -> row.setReadAt(now));
        notifications.saveAll(rows);
        return notifications.countByRecipientIdAndReadAtIsNull(user.getId());
    }
}
