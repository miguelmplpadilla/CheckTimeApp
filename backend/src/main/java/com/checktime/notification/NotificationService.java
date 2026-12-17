package com.checktime.notification;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

@Service
public class NotificationService {

    private final NotificationRepository repository;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public NotificationsView current() {
        Instant now = clock.instant();
        return new NotificationsView(
                repository.findUpcoming(NotificationType.EVENT, now, 20)
                        .stream().map(NotificationItem::of).toList(),
                repository.findLatest(NotificationType.NOTICE, now, 20)
                        .stream().map(NotificationItem::of).toList());
    }
}
