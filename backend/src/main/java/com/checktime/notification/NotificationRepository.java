package com.checktime.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop20ByTypeAndDateGreaterThanEqualOrderByDateAsc(NotificationType type, Instant from);

    List<Notification> findTop20ByTypeAndDateLessThanEqualOrderByDateDesc(NotificationType type, Instant until);
}
