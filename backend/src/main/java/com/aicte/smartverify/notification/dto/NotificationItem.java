package com.aicte.smartverify.notification.dto;

import com.aicte.smartverify.notification.entity.Notification;
import java.time.Instant;

public record NotificationItem(Long id, Long applicationId, String title, String message, Instant createdAt, Instant readAt) {
    public static NotificationItem from(Notification row) {
        return new NotificationItem(row.getId(), row.getApplicationId(), row.getTitle(), row.getMessage(), row.getCreatedAt(), row.getReadAt());
    }
}
