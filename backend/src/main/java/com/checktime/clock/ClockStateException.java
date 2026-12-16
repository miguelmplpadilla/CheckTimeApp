package com.checktime.clock;

/** Accion no valida para el estado actual del reloj. */
public class ClockStateException extends RuntimeException {
    public ClockStateException(String message) {
        super(message);
    }
}
