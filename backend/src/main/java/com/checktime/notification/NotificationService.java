package com.checktime.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@Transactional(readOnly = true)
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
                repository.findTop20ByTypeAndDateGreaterThanEqualOrderByDateAsc(NotificationType.EVENT, now)
                        .stream().map(NotificationItem::of).toList(),
                repository.findTop20ByTypeAndDateLessThanEqualOrderByDateDesc(NotificationType.NOTICE, now)
                        .stream().map(NotificationItem::of).toList());
    }
}
