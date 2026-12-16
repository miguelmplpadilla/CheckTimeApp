import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export type ClockState = 'IDLE' | 'WORKING' | 'PAUSED' | 'STOPPED';

export interface ClockStatus {
  state: ClockState;
  /** Tiempo trabajado hoy, sin pausas. */
  workedMillis: number;
  /** Duracion de la pausa en curso. */
  pauseMillis: number;
}

export type ClockEventType = 'CLOCK_IN' | 'PAUSE_START' | 'PAUSE_END' | 'CLOCK_OUT';

export interface ClockEvent {
  type: ClockEventType;
  /** Fecha/hora ISO-8601. */
  at: string;
  /** Fin del estado que inicia este evento; null si sigue en curso o es la ultima salida. */
  endedAt: string | null;
  /** Tiempo en ese estado (hasta ahora si sigue en curso); null en la ultima salida. */
  durationMillis: number | null;
}

@Injectable({ providedIn: 'root' })
export class ClockService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/clock';

  status(): Observable<ClockStatus> {
    return this.http.get<ClockStatus>(this.baseUrl);
  }

  history(): Observable<ClockEvent[]> {
    return this.http.get<ClockEvent[]>(`${this.baseUrl}/history`);
  }

  start(): Observable<ClockStatus> {
    return this.http.post<ClockStatus>(`${this.baseUrl}/start`, null);
  }

  pause(): Observable<ClockStatus> {
    return this.http.post<ClockStatus>(`${this.baseUrl}/pause`, null);
  }

  resume(): Observable<ClockStatus> {
    return this.http.post<ClockStatus>(`${this.baseUrl}/resume`, null);
  }

  stop(): Observable<ClockStatus> {
    return this.http.post<ClockStatus>(`${this.baseUrl}/stop`, null);
  }
}
