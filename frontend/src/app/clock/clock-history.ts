import { Component, computed, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ClockEvent, ClockEventType } from './clock.service';

interface HistoryRow extends ClockEvent {
  /** Duracion a mostrar, incluyendo lo transcurrido en directo si el estado sigue en curso. */
  shownMillis: number | null;
  ongoing: boolean;
}

interface DayGroup {
  day: string;
  rows: HistoryRow[];
}

const LABELS: Record<ClockEventType, string> = {
  CLOCK_IN: 'Entrada',
  PAUSE_START: 'Inicio de pausa',
  PAUSE_END: 'Fin de pausa',
  CLOCK_OUT: 'Salida',
};

/** Estado en el que se queda tras cada evento. */
const STATES: Record<ClockEventType, string> = {
  CLOCK_IN: 'Trabajando',
  PAUSE_START: 'En pausa',
  PAUSE_END: 'Trabajando',
  CLOCK_OUT: 'Desconectado',
};

/** Historial de fichajes agrupado por dia, del mas reciente al mas antiguo. */
@Component({
  selector: 'app-clock-history',
  imports: [DatePipe],
  templateUrl: './clock-history.html',
  styleUrl: './clock-history.scss',
})
export class ClockHistory {
  readonly events = input.required<ClockEvent[]>();
  /** Milisegundos transcurridos desde que se cargo el historial. */
  readonly elapsed = input(0);

  protected readonly labels = LABELS;
  protected readonly states = STATES;

  protected readonly groups = computed<DayGroup[]>(() => {
    const elapsed = this.elapsed();
    const groups: DayGroup[] = [];
    for (const event of this.events()) {
      const ongoing = event.endedAt === null && event.durationMillis !== null;
      const row: HistoryRow = {
        ...event,
        ongoing,
        shownMillis: event.durationMillis === null ? null : event.durationMillis + (ongoing ? elapsed : 0),
      };
      const day = new Date(event.at).toDateString();
      const last = groups[groups.length - 1];
      if (last?.day === day) {
        last.rows.push(row);
      } else {
        groups.push({ day, rows: [row] });
      }
    }
    return groups;
  });

  protected formatDuration(ms: number): string {
    const total = Math.floor(ms / 1000);
    const h = Math.floor(total / 3600);
    const m = Math.floor((total % 3600) / 60);
    const s = total % 60;
    const pad = (n: number) => String(n).padStart(2, '0');
    if (h > 0) return `${h}h ${pad(m)}m ${pad(s)}s`;
    if (m > 0) return `${m}m ${pad(s)}s`;
    return `${s}s`;
  }
}
