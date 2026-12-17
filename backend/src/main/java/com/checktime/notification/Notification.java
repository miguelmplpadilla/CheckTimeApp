package com.checktime.notification;

import java.time.Instant;

/** Evento o aviso para toda la empresa. */
public class Notification {

    /** Null hasta que se guarda. */
    private String id;
    private final NotificationType type;
    private final String title;
    private final String message;
    /** Para eventos: cuando ocurre. Para avisos: cuando se publico. */
    private final Instant date;

    public Notification(NotificationType type, String title, String message, Instant date) {
        this(null, type, title, message, date);
    }

    Notification(String id, NotificationType type, String title, String message, Instant date) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.message = message;
        this.date = date;
    }

    void assignId(String id) {
        this.id = id;
    }

    public String getId() { return id; }
    public NotificationType getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Instant getDate() { return date; }
}
