package com.checktime.clock;

import com.checktime.support.FirestoreTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.*;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class ClockServiceTest extends FirestoreTest {

    @Autowired
    WorkSessionRepository repository;

    MutableClock clock;
    ClockService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-11T08:00:00Z"), ZoneOffset.UTC);
        service = new ClockService(repository, user, clock);
    }

    @Test
    void initialStateIsIdle() {
        ClockStatus s = service.status();
        assertThat(s.state()).isEqualTo(ClockState.IDLE);
        assertThat(s.workedMillis()).isZero();
    }

    @Test
    void fullDayWithPauseThenRestartWithPausesAgain() {
        service.start();
        clock.advance(Duration.ofHours(2));
        assertThat(service.status().workedMillis()).isEqualTo(Duration.ofHours(2).toMillis());

        ClockStatus paused = service.pause();
        assertThat(paused.state()).isEqualTo(ClockState.PAUSED);
        clock.advance(Duration.ofMinutes(30));
        assertThat(service.status().pauseMillis()).isEqualTo(Duration.ofMinutes(30).toMillis());
        assertThat(service.status().workedMillis()).isEqualTo(Duration.ofHours(2).toMillis());

        assertThat(service.resume().state()).isEqualTo(ClockState.WORKING);
        clock.advance(Duration.ofHours(1));

        ClockStatus stopped = service.stop();
        assertThat(stopped.state()).isEqualTo(ClockState.STOPPED);
        assertThat(stopped.workedMillis()).isEqualTo(Duration.ofHours(3).toMillis());

        // Segundo fichaje del dia: funciona igual, con pausas
        clock.advance(Duration.ofHours(1));
        ClockStatus restarted = service.start();
        assertThat(restarted.state()).isEqualTo(ClockState.WORKING);
        clock.advance(Duration.ofMinutes(45));
        assertThat(service.pause().state()).isEqualTo(ClockState.PAUSED);
        clock.advance(Duration.ofMinutes(10));
        service.resume();
        clock.advance(Duration.ofMinutes(15));
        assertThat(service.stop().workedMillis()).isEqualTo(Duration.ofMinutes(240).toMillis());
    }

    @Test
    void stopWhilePausedClosesThePause() {
        service.start();
        clock.advance(Duration.ofHours(1));
        service.pause();
        clock.advance(Duration.ofMinutes(20));
        ClockStatus s = service.stop();
        assertThat(s.state()).isEqualTo(ClockState.STOPPED);
        assertThat(s.pauseMillis()).isZero();
        assertThat(s.workedMillis()).isEqualTo(Duration.ofHours(1).toMillis());
    }

    @Test
    void invalidTransitionsAreRejected() {
        assertThatThrownBy(service::stop).isInstanceOf(ClockStateException.class);
        assertThatThrownBy(service::pause).isInstanceOf(ClockStateException.class);
        service.start();
        assertThatThrownBy(service::start).isInstanceOf(ClockStateException.class);
        assertThatThrownBy(service::resume).isInstanceOf(ClockStateException.class);
    }

    @Test
    void newDayAllowsPausesAgain() {
        service.start();
        clock.advance(Duration.ofHours(8));
        service.stop();
        clock.advance(Duration.ofDays(1));
        ClockStatus s = service.status();
        assertThat(s.state()).isEqualTo(ClockState.IDLE);
        assertThat(s.workedMillis()).isZero();
    }

    @Test
    void historyListsEventsNewestFirst() {
        Instant t0 = clock.instant();
        service.start();
        clock.advance(Duration.ofHours(1));
        service.pause();
        clock.advance(Duration.ofMinutes(10));
        service.resume();
        clock.advance(Duration.ofHours(1));
        service.stop();
        clock.advance(Duration.ofMinutes(5));
        service.start();
        clock.advance(Duration.ofMinutes(5));
        service.pause();
        clock.advance(Duration.ofMinutes(5));
        service.stop(); // parar en pausa: no se registra fin de pausa aparte

        assertThat(service.history()).extracting(ClockEvent::type).containsExactly(
                ClockEvent.Type.CLOCK_OUT, ClockEvent.Type.PAUSE_START, ClockEvent.Type.CLOCK_IN,
                ClockEvent.Type.CLOCK_OUT, ClockEvent.Type.PAUSE_END, ClockEvent.Type.PAUSE_START,
                ClockEvent.Type.CLOCK_IN);
        List<ClockEvent> history = service.history();
        assertThat(history.get(history.size() - 1).at()).isEqualTo(t0);
    }

    @Test
    void historyIncludesTimeSpentInEachState() {
        service.start();
        clock.advance(Duration.ofHours(1));
        service.pause();
        clock.advance(Duration.ofMinutes(10));
        service.resume();
        clock.advance(Duration.ofHours(2));
        service.stop();
        clock.advance(Duration.ofMinutes(30));
        service.start();
        clock.advance(Duration.ofMinutes(20)); // sigue trabajando

        assertThat(service.history()).extracting(ClockEvent::type, ClockEvent::durationMillis).containsExactly(
                tuple(ClockEvent.Type.CLOCK_IN, Duration.ofMinutes(20).toMillis()),   // en curso
                tuple(ClockEvent.Type.CLOCK_OUT, Duration.ofMinutes(30).toMillis()),  // desconectado
                tuple(ClockEvent.Type.PAUSE_END, Duration.ofHours(2).toMillis()),     // trabajando
                tuple(ClockEvent.Type.PAUSE_START, Duration.ofMinutes(10).toMillis()),// en pausa
                tuple(ClockEvent.Type.CLOCK_IN, Duration.ofHours(1).toMillis()));     // trabajando
        assertThat(service.history().get(0).endedAt()).isNull();

        service.stop();
        ClockEvent lastOut = service.history().get(0);
        assertThat(lastOut.type()).isEqualTo(ClockEvent.Type.CLOCK_OUT);
        assertThat(lastOut.durationMillis()).isNull();
    }

    @Test
    void eachUserOnlySeesTheirOwnClock() {
        service.start();
        clock.advance(Duration.ofHours(1));

        String first = user.uid();
        user.signInAs("otro-empleado", "otro@checktime.test");
        assertThat(service.status().state()).isEqualTo(ClockState.IDLE);
        assertThat(service.history()).isEmpty();
        service.start(); // puede fichar aunque el otro este trabajando

        user.signInAs(first, "empleado@checktime.test");
        assertThat(service.status().workedMillis()).isEqualTo(Duration.ofHours(1).toMillis());
        assertThat(service.history()).hasSize(1);
    }

    static class MutableClock extends Clock {
        private Instant now;
        private final ZoneId zone;

        MutableClock(Instant now, ZoneId zone) {
            this.now = now;
            this.zone = zone;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId zone) { return new MutableClock(now, zone); }
        @Override public Instant instant() { return now; }
    }
}
