package com.checktime.clock;

import java.time.Duration;
import java.time.Instant;

/** Una pausa dentro de un tramo de trabajo. */
public class PauseInterval {

    private final Instant startedAt;
    private Instant endedAt;

    PauseInterval(Instant startedAt, Instant endedAt) {
        this.startedAt = startedAt;
        this.endedAt = endedAt;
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

    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
}
