package com.checktime.clock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Un tramo de trabajo: desde que se ficha (play) hasta que se desficha (stop), con sus pausas.
 */
public class WorkSession {

    private final String id;
    private final Instant startedAt;
    private Instant endedAt;
    /** Ordenadas por inicio. */
    private final List<PauseInterval> pauses;

    WorkSession(String id, Instant startedAt, Instant endedAt, List<PauseInterval> pauses) {
        this.id = id;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.pauses = new ArrayList<>(pauses);
    }

    public boolean isOpen() {
        return endedAt == null;
    }

    public Optional<PauseInterval> openPause() {
        return pauses.stream().filter(PauseInterval::isOpen).findFirst();
    }

    public boolean isPaused() {
        return openPause().isPresent();
    }

    public void pause(Instant now) {
        if (!isOpen()) throw new ClockStateException("La sesion ya esta cerrada");
        if (isPaused()) throw new ClockStateException("Ya estas en pausa");
        pauses.add(new PauseInterval(now, null));
    }

    public void resume(Instant now) {
        PauseInterval pause = openPause()
                .orElseThrow(() -> new ClockStateException("No hay ninguna pausa activa"));
        pause.close(now);
    }

    public void stop(Instant now) {
        if (!isOpen()) throw new ClockStateException("La sesion ya esta cerrada");
        openPause().ifPresent(p -> p.close(now));
        this.endedAt = now;
    }

    public Duration pausedTime(Instant now) {
        return pauses.stream().map(p -> p.duration(now)).reduce(Duration.ZERO, Duration::plus);
    }

    /** Tiempo efectivo trabajado (descontando pausas). */
    public Duration workedTime(Instant now) {
        Instant end = endedAt != null ? endedAt : now;
        return Duration.between(startedAt, end).minus(pausedTime(now));
    }

    public String getId() { return id; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public List<PauseInterval> getPauses() { return List.copyOf(pauses); }
}
