package com.checktime.clock;

import com.checktime.auth.CurrentUser;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Fichajes del usuario que ha iniciado sesion. */
@Service
public class ClockService {

    private final WorkSessionRepository repository;
    private final CurrentUser user;
    private final Clock clock;

    public ClockService(WorkSessionRepository repository, CurrentUser user, Clock clock) {
        this.repository = repository;
        this.user = user;
        this.clock = clock;
    }

    public ClockStatus status() {
        Instant now = clock.instant();
        String uid = user.uid();
        List<WorkSession> today = repository.findStartedSince(uid, startOfToday());
        Optional<WorkSession> open = repository.findOpen(uid);

        Duration worked = today.stream().map(s -> s.workedTime(now)).reduce(Duration.ZERO, Duration::plus);
        // Una sesion abierta que empezo ayer (turno que cruza la medianoche) tambien cuenta.
        if (open.isPresent() && today.stream().noneMatch(s -> s.getId().equals(open.get().getId()))) {
            worked = worked.plus(open.get().workedTime(now));
        }

        if (open.isPresent()) {
            WorkSession s = open.get();
            long pauseMillis = s.openPause().map(p -> p.duration(now).toMillis()).orElse(0L);
            ClockState state = s.isPaused() ? ClockState.PAUSED : ClockState.WORKING;
            return new ClockStatus(state, worked.toMillis(), pauseMillis);
        }
        ClockState state = today.isEmpty() ? ClockState.IDLE : ClockState.STOPPED;
        return new ClockStatus(state, worked.toMillis(), 0);
    }

    /**
     * Historial de fichajes (entradas, pausas y salidas), del mas reciente al mas antiguo.
     * Cada evento incluye cuanto duro el estado que inicia: trabajando, en pausa o desconectado.
     */
    public List<ClockEvent> history() {
        Instant now = clock.instant();
        record Point(ClockEvent.Type type, Instant at) {}

        List<Point> points = new ArrayList<>();
        for (WorkSession s : repository.findLatest(user.uid(), 50)) {
            points.add(new Point(ClockEvent.Type.CLOCK_IN, s.getStartedAt()));
            for (PauseInterval p : s.getPauses()) {
                points.add(new Point(ClockEvent.Type.PAUSE_START, p.getStartedAt()));
                // Si se para estando en pausa, la pausa termina con la salida: no hay "fin de pausa" aparte.
                if (p.getEndedAt() != null && !p.getEndedAt().equals(s.getEndedAt())) {
                    points.add(new Point(ClockEvent.Type.PAUSE_END, p.getEndedAt()));
                }
            }
            if (s.getEndedAt() != null) {
                points.add(new Point(ClockEvent.Type.CLOCK_OUT, s.getEndedAt()));
            }
        }
        points.sort(Comparator.comparing(Point::at));

        List<ClockEvent> events = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            Point p = points.get(i);
            Instant endedAt = i + 1 < points.size() ? points.get(i + 1).at() : null;
            Long duration;
            if (endedAt != null) {
                duration = Duration.between(p.at(), endedAt).toMillis();
            } else if (p.type() == ClockEvent.Type.CLOCK_OUT) {
                duration = null; // ultima salida: no hay siguiente fichaje
            } else {
                duration = Duration.between(p.at(), now).toMillis(); // estado en curso
            }
            events.add(new ClockEvent(p.type(), p.at(), endedAt, duration));
        }
        Collections.reverse(events);
        return events;
    }

    /** Fichar (play). */
    public ClockStatus start() {
        if (!repository.startIfNoneOpen(user.uid(), clock.instant())) {
            throw new ClockStateException("Ya hay un fichaje en curso");
        }
        return status();
    }

    public ClockStatus pause() {
        Instant now = clock.instant();
        repository.updateOpen(user.uid(), s -> s.pause(now));
        return status();
    }

    public ClockStatus resume() {
        Instant now = clock.instant();
        repository.updateOpen(user.uid(), s -> s.resume(now));
        return status();
    }

    /** Desfichar (stop). Cierra tambien la pausa si la hubiera. */
    public ClockStatus stop() {
        Instant now = clock.instant();
        repository.updateOpen(user.uid(), s -> s.stop(now));
        return status();
    }

    private Instant startOfToday() {
        return LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant();
    }
}
