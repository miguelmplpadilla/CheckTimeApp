import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { ClockEvent, ClockService, ClockStatus } from './clock.service';
import { ClockHistory } from './clock-history';

type PrimaryAction = 'start' | 'pause' | 'resume';

@Component({
  selector: 'app-time-clock',
  imports: [ClockHistory],
  templateUrl: './time-clock.html',
  styleUrl: './time-clock.scss',
})
export class TimeClock implements OnInit {
  private readonly clock = inject(ClockService);

  protected readonly status = signal<ClockStatus | null>(null);
  protected readonly history = signal<ClockEvent[]>([]);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  /** Momento (ms) en que se recibio el ultimo estado del servidor; el contador avanza a partir de ahi. */
  private readonly syncedAt = signal(Date.now());
  private readonly now = signal(Date.now());

  private readonly elapsedSinceSync = computed(() => Math.max(0, this.now() - this.syncedAt()));

  /** Momento (ms) en que se recibio el historial, para que el estado en curso siga contando. */
  private readonly historySyncedAt = signal(Date.now());
  protected readonly historyElapsed = computed(() => Math.max(0, this.now() - this.historySyncedAt()));

  protected readonly workedMillis = computed(() => {
    const s = this.status();
    if (!s) return 0;
    return s.workedMillis + (s.state === 'WORKING' ? this.elapsedSinceSync() : 0);
  });

  protected readonly pauseMillis = computed(() => {
    const s = this.status();
    if (!s || s.state !== 'PAUSED') return 0;
    return s.pauseMillis + this.elapsedSinceSync();
  });

  /**
   * Boton principal (play/pausa):
   *  - Sin fichar o desfichado -> Play (fichar)
   *  - Trabajando -> Pausa
   *  - En pausa -> Play (reanudar)
   */
  protected readonly primaryAction = computed<PrimaryAction | null>(() => {
    switch (this.status()?.state) {
      case 'IDLE':
      case 'STOPPED':
        return 'start';
      case 'WORKING':
        return 'pause';
      case 'PAUSED':
        return 'resume';
      default:
        return null;
    }
  });

  /** El boton de parar solo aparece cuando hay un fichaje en curso (trabajando o en pausa). */
  protected readonly showStop = computed(() => {
    const state = this.status()?.state;
    return state === 'WORKING' || state === 'PAUSED';
  });

  constructor() {
    const timer = setInterval(() => this.now.set(Date.now()), 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  ngOnInit(): void {
    this.run(this.clock.status());
  }

  protected onPrimary(): void {
    switch (this.primaryAction()) {
      case 'start':
        return this.run(this.clock.start());
      case 'pause':
        return this.run(this.clock.pause());
      case 'resume':
        return this.run(this.clock.resume());
    }
  }

  protected onStop(): void {
    this.run(this.clock.stop());
  }

  protected format(ms: number): string {
    const totalSeconds = Math.floor(ms / 1000);
    const h = Math.floor(totalSeconds / 3600);
    const m = Math.floor((totalSeconds % 3600) / 60);
    const s = totalSeconds % 60;
    return [h, m, s].map((n) => String(n).padStart(2, '0')).join(':');
  }

  /** Ejecuta una accion del reloj y despues refresca el historial. */
  private run(request: Observable<ClockStatus>): void {
    this.busy.set(true);
    request.subscribe({
      next: (status) => {
        const t = Date.now();
        this.syncedAt.set(t);
        this.now.set(t);
        this.status.set(status);
        this.error.set(null);
        this.busy.set(false);
        this.loadHistory();
      },
      error: (err) => {
        this.error.set(err?.error?.detail ?? 'No se ha podido conectar con el servidor');
        this.busy.set(false);
      },
    });
  }

  private loadHistory(): void {
    this.clock.history().subscribe({
      next: (events) => {
        this.historySyncedAt.set(Date.now());
        this.history.set(events);
      },
      error: () => this.error.set('No se ha podido cargar el historial'),
    });
  }
}
