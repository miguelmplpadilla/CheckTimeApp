package com.checktime.notification;

import java.util.List;

/**
 * @param upcomingEvents eventos que aun no han pasado, del mas proximo al mas lejano
 * @param notices        avisos ya publicados, del mas reciente al mas antiguo
 */
public record NotificationsView(List<NotificationItem> upcomingEvents, List<NotificationItem> notices) {
}
