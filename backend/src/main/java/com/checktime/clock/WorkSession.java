package com.checktime.clock;

import jakarta.persistence.*;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Un tramo de trabajo: desde que se ficha (play) hasta que se desficha (stop), con sus pausas.
 */
@Entity
@Table(name = "work_session")
public class WorkSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant endedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("startedAt ASC")
    private List<PauseInterval> pauses = new ArrayList<>();

    protected WorkSession() {
    }

    public WorkSession(Instant startedAt) {
        this.startedAt = startedAt;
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
        pauses.add(new PauseInterval(this, now));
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

    public Long getId() { return id; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public List<PauseInterval> getPauses() { return pauses; }
}
