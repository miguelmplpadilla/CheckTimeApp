package com.checktime.clock;

import java.time.Instant;

/**
 * Una entrada del historial de fichajes.
 *
 * @param type           tipo de evento
 * @param at             momento del evento
 * @param endedAt        fin del estado que inicia este evento (null si sigue en curso o es la ultima salida)
 * @param durationMillis tiempo en ese estado; si sigue en curso, hasta ahora. Null en la ultima salida.
 */
public record ClockEvent(Type type, Instant at, Instant endedAt, Long durationMillis) {

    public enum Type {
        /** Empieza a trabajar. */
        CLOCK_IN,
        /** Empieza una pausa. */
        PAUSE_START,
        /** Vuelve a trabajar tras la pausa. */
        PAUSE_END,
        /** Desconectado hasta el siguiente fichaje. */
        CLOCK_OUT
    }
}
