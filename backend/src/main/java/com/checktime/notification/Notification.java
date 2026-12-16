package com.checktime.notification;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    @Column(length = 1000)
    private String message;

    /** Para eventos: cuando ocurre. Para avisos: cuando se publico. */
    @Column(nullable = false)
    private Instant date;

    protected Notification() {
    }

    public Notification(NotificationType type, String title, String message, Instant date) {
        this.type = type;
        this.title = title;
        this.message = message;
        this.date = date;
    }

    public Long getId() { return id; }
    public NotificationType getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Instant getDate() { return date; }
}
