import { Component, computed, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Holiday, HolidayScope } from '../calendar/holiday.service';
import { MONTHS, WEEKDAYS, daysInMonth, isoDate, mondayOffset, todayIso } from './dates';

/** Marca extra para un dia (p. ej. dias libres solicitados). */
export interface DayMark {
  /** Clase CSS que se aplica al dia. */
  cssClass: string;
  /** Texto corto (titulo del bloque en el recuadro emergente). */
  label: string;
  /** Lineas de detalle, p. ej. quien esta de vacaciones. */
  lines?: string[];
}

/** Contenido del recuadro que aparece al pasar el raton por un dia. */
interface DayTooltip {
  date: string;
  holidays: { name: string; scope: HolidayScope }[];
  mark: DayMark | null;
}

export const SCOPE_LABELS: Record<HolidayScope, string> = {
  NATIONAL: 'Nacional',
  REGIONAL: 'Autonómico',
  LOCAL: 'Local',
};

const SCOPE_PRIORITY: HolidayScope[] = ['NATIONAL', 'REGIONAL', 'LOCAL'];

interface DayCell {
  iso: string;
  day: number;
  weekend: boolean;
  today: boolean;
  scope: HolidayScope | null;
  mark: DayMark | null;
  tooltip: DayTooltip | null;
  /** Texto para lectores de pantalla. */
  ariaLabel: string;
}

interface MonthView {
  name: string;
  offset: number[];
  days: DayCell[];
}

/** Calendario de un año completo con los festivos coloreados por ambito. */
@Component({
  selector: 'app-year-calendar',
  imports: [DatePipe],
  templateUrl: './year-calendar.html',
  styleUrl: './year-calendar.scss',
  host: { '[class.compact]': 'compact()' },
})
export class YearCalendar {
  readonly year = input.required<number>();
  readonly holidays = input<Holiday[]>([]);
  readonly marks = input<ReadonlyMap<string, DayMark>>(new Map());
  readonly selectedDate = input<string | null>(null);
  /** Version pequeña que se ajusta a la altura disponible. */
  readonly compact = input(false);

  readonly dayClick = output<string>();

  protected readonly weekdays = WEEKDAYS;
  protected readonly scopeLabels = SCOPE_LABELS;

  /** Dia sobre el que esta el raton (o el foco), con la posicion del recuadro. */
  protected readonly hovered = signal<{ tooltip: DayTooltip; x: number; y: number; below: boolean } | null>(null);

  protected readonly months = computed<MonthView[]>(() => {
    const year = this.year();
    const marks = this.marks();
    const today = todayIso();
    const byDate = new Map<string, Holiday[]>();
    for (const h of this.holidays()) byDate.set(h.date, [...(byDate.get(h.date) ?? []), h]);

    return MONTHS.map((name, m) => {
      const offset = mondayOffset(year, m);
      const days: DayCell[] = [];
      for (let d = 1; d <= daysInMonth(year, m); d++) {
        const iso = isoDate(year, m, d);
        const holidays = byDate.get(iso) ?? [];
        const mark = marks.get(iso) ?? null;
        const tooltip: DayTooltip | null =
          holidays.length || mark
            ? { date: iso, holidays: holidays.map((h) => ({ name: h.name, scope: h.scope })), mark }
            : null;
        const ariaParts = [
          ...holidays.map((h) => `${h.name} (${SCOPE_LABELS[h.scope]})`),
          ...(mark ? [mark.label, ...(mark.lines ?? [])] : []),
        ];
        days.push({
          iso,
          day: d,
          weekend: (offset + d - 1) % 7 >= 5,
          today: iso === today,
          scope: SCOPE_PRIORITY.find((s) => holidays.some((h) => h.scope === s)) ?? null,
          mark,
          tooltip,
          ariaLabel: iso + (ariaParts.length ? ': ' + ariaParts.join('; ') : ''),
        });
      }
      return { name, offset: Array(offset).fill(0), days };
    });
  });

  protected showTooltip(cell: DayCell, target: EventTarget | null): void {
    if (!cell.tooltip || !(target instanceof HTMLElement)) {
      this.hovered.set(null);
      return;
    }
    const rect = target.getBoundingClientRect();
    // Si el dia esta muy arriba, el recuadro sale por debajo
    const below = rect.top < 160;
    this.hovered.set({
      tooltip: cell.tooltip,
      x: rect.left + rect.width / 2,
      y: below ? rect.bottom + 8 : rect.top - 8,
      below,
    });
  }

  protected hideTooltip(): void {
    this.hovered.set(null);
  }
}
