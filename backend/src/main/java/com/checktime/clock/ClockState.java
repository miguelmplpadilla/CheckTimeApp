package com.checktime.clock;

public enum ClockState {
    /** Aun no se ha fichado hoy. */
    IDLE,
    /** Fichado y trabajando. */
    WORKING,
    /** Fichado pero en pausa. */
    PAUSED,
    /** Se ha desfichado al menos una vez hoy y no hay sesion abierta. */
    STOPPED
}
