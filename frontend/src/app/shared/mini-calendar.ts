import { Component, computed, effect, input, output, signal } from '@angular/core';
import { MONTHS, WEEKDAYS, daysInMonth, isoDate, mondayOffset, parseIso, todayIso } from './dates';

interface MiniDay {
  iso: string;
  day: number;
  weekend: boolean;
  holiday: boolean;
  /** Ya pedido en otra solicitud. */
  blocked: boolean;
  disabled: boolean;
  today: boolean;
}

/** Calendario pequeño de un mes para elegir una fecha. */
@Component({
  selector: 'app-mini-calendar',
  templateUrl: './mini-calendar.html',
  styleUrl: './mini-calendar.scss',
})
export class MiniCalendar {
  /** Fecha seleccionada (YYYY-MM-DD). */
  readonly value = input<string | null>(null);
  /** Primera fecha permitida (YYYY-MM-DD). */
  readonly min = input<string | null>(null);
  /** Ultima fecha permitida (YYYY-MM-DD). */
  readonly max = input<string | null>(null);
  /** Fechas que no se pueden elegir porque ya estan pedidas. */
  readonly blockedDates = input<ReadonlySet<string>>(new Set());
  /** Fechas festivas, para mostrarlas marcadas. */
  readonly holidayDates = input<ReadonlySet<string>>(new Set());
  /** Otro extremo del rango, para resaltar el periodo. */
  readonly rangeStart = input<string | null>(null);
  readonly rangeEnd = input<string | null>(null);

  readonly picked = output<string>();
  /** Se emite al cambiar de mes, por si hay que cargar festivos de otro año. */
  readonly yearShown = output<number>();

  protected readonly weekdays = WEEKDAYS;
  protected readonly shown = signal(this.initialMonth(null));

  constructor() {
    // Abrir en el mes de la fecha seleccionada (o de la minima, o el actual).
    effect(() => {
      const start = this.initialMonth(this.value() ?? this.min());
      this.shown.set(start);
    });
    effect(() => this.yearShown.emit(this.shown().year));
  }

  protected readonly title = computed(() => `${MONTHS[this.shown().month]} ${this.shown().year}`);

  protected readonly offset = computed(() => Array(mondayOffset(this.shown().year, this.shown().month)).fill(0));

  protected readonly days = computed<MiniDay[]>(() => {
    const { year, month } = this.shown();
    const min = this.min();
    const max = this.max();
    const blocked = this.blockedDates();
    const holidays = this.holidayDates();
    const today = todayIso();
    const offset = mondayOffset(year, month);
    const days: MiniDay[] = [];
    for (let d = 1; d <= daysInMonth(year, month); d++) {
      const iso = isoDate(year, month, d);
      days.push({
        iso,
        day: d,
        weekend: (offset + d - 1) % 7 >= 5,
        holiday: holidays.has(iso),
        blocked: blocked.has(iso),
        disabled: (min !== null && iso < min) || (max !== null && iso > max) || blocked.has(iso),
        today: iso === today,
      });
    }
    return days;
  });

  protected inRange(iso: string): boolean {
    const a = this.rangeStart();
    const b = this.rangeEnd();
    return a !== null && b !== null && iso >= a && iso <= b;
  }

  protected move(delta: number): void {
    this.shown.update(({ year, month }) => {
      const d = new Date(year, month + delta, 1);
      return { year: d.getFullYear(), month: d.getMonth() };
    });
  }

  private initialMonth(iso: string | null): { year: number; month: number } {
    const d = iso ? parseIso(iso) : new Date();
    return { year: d.getFullYear(), month: d.getMonth() };
  }
}
