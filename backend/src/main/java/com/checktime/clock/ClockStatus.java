package com.checktime.clock;

/**
 * Estado del reloj de fichaje.
 *
 * @param state        estado actual
 * @param workedMillis tiempo trabajado hoy (sin pausas)
 * @param pauseMillis  duracion de la pausa en curso (0 si no hay)
 */
public record ClockStatus(ClockState state, long workedMillis, long pauseMillis) {
}
