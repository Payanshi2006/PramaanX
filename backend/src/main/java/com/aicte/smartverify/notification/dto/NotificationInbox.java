package com.aicte.smartverify.notification.dto;

import com.aicte.smartverify.common.dto.ActivityPage;

public record NotificationInbox(ActivityPage<NotificationItem> notifications, long unreadCount) {}
