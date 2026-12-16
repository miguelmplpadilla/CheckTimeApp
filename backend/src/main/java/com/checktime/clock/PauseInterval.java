package com.checktime.clock;

import jakarta.persistence.*;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "pause_interval")
public class PauseInterval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "session_id")
    private WorkSession session;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant endedAt;

    protected PauseInterval() {
    }

    PauseInterval(WorkSession session, Instant startedAt) {
        this.session = session;
        this.startedAt = startedAt;
    }

    public boolean isOpen() {
        return endedAt == null;
    }

    void close(Instant now) {
        this.endedAt = now;
    }

    public Duration duration(Instant now) {
        return Duration.between(startedAt, endedAt != null ? endedAt : now);
    }

    public Long getId() { return id; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
}
