package com.checktime.notification;

import java.time.Instant;

public record NotificationItem(String id, NotificationType type, String title, String message, Instant date) {

    static NotificationItem of(Notification n) {
        return new NotificationItem(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getDate());
    }
}
