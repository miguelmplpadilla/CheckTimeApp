package com.checktime.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class NotificationServiceTest {

    @Autowired
    NotificationRepository repository;

    @Test
    void splitsUpcomingEventsAndNoticesInTheRightOrder() {
        Instant now = Instant.parse("2026-12-11T10:00:00Z");
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        repository.saveAll(java.util.List.of(
                new Notification(NotificationType.EVENT, "pasado", null, now.minus(Duration.ofDays(1))),
                new Notification(NotificationType.EVENT, "lejano", null, now.plus(Duration.ofDays(5))),
                new Notification(NotificationType.EVENT, "proximo", null, now.plus(Duration.ofHours(1))),
                new Notification(NotificationType.NOTICE, "antiguo", null, now.minus(Duration.ofDays(3))),
                new Notification(NotificationType.NOTICE, "reciente", null, now.minus(Duration.ofHours(1))),
                new Notification(NotificationType.NOTICE, "programado", null, now.plus(Duration.ofDays(1)))));

        NotificationsView view = new NotificationService(repository, clock).current();

        assertThat(view.upcomingEvents()).extracting(NotificationItem::title).containsExactly("proximo", "lejano");
        assertThat(view.notices()).extracting(NotificationItem::title).containsExactly("reciente", "antiguo");
    }
}
