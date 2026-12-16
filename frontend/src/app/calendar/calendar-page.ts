import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Holiday, HolidayScope, HolidayService, Municipality } from './holiday.service';
import { MunicipalityPicker } from './municipality-picker';
import { DayMark, SCOPE_LABELS, YearCalendar } from '../shared/year-calendar';
import { datesBetween, isWeekend, parseIso } from '../shared/dates';
import { LEAVE_STATUS_LABELS, LEAVE_TYPE_LABELS, LeaveService, TeamLeave } from '../vacations/leave.service';

export { SCOPE_LABELS };

@Component({
  selector: 'app-calendar-page',
  imports: [DatePipe, MunicipalityPicker, YearCalendar],
  templateUrl: './calendar-page.html',
  styleUrl: './calendar-page.scss',
})
export class CalendarPage implements OnInit {
  private readonly service = inject(HolidayService);
  private readonly leaves = inject(LeaveService);

  protected readonly scopeLabels = SCOPE_LABELS;

  protected readonly year = signal(new Date().getFullYear());
  protected readonly municipality = signal<Municipality | null>(null);
  protected readonly holidays = signal<Holiday[]>([]);
  protected readonly teamLeaves = signal<TeamLeave[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  /** Formulario de festivo local. */
  protected readonly newDate = signal('');
  protected readonly newName = signal('');
  protected readonly formError = signal<string | null>(null);

  /**
   * Dias laborables con alguien de vacaciones (no se marcan fines de semana ni festivos,
   * igual que no cuentan al pedirlas). El recuadro emergente dice quien es.
   */
  protected readonly leaveMarks = computed(() => {
    const holidayDates = new Set(this.holidays().map((h) => h.date));
    const byDay = new Map<string, TeamLeave[]>();
    for (const leave of this.teamLeaves()) {
      for (const iso of datesBetween(leave.startDate, leave.endDate)) {
        if (isWeekend(parseIso(iso)) || holidayDates.has(iso)) continue;
        byDay.set(iso, [...(byDay.get(iso) ?? []), leave]);
      }
    }
    const marks = new Map<string, DayMark>();
    for (const [iso, list] of byDay) {
      const mine = list.some((l) => l.mine);
      marks.set(iso, {
        cssClass: mine ? 'team-leave mine' : 'team-leave',
        label: list.length === 1 ? 'De vacaciones:' : `De vacaciones (${list.length} personas):`,
        lines: list.map(
          (l) =>
            `${l.mine ? 'Tú' : l.employeeName} · ${LEAVE_TYPE_LABELS[l.type]} (${LEAVE_STATUS_LABELS[l.status].toLowerCase()})`,
        ),
      });
    }
    return marks;
  });

  /** Personas distintas con vacaciones este año. */
  protected readonly peopleOnLeave = computed(() => new Set(this.teamLeaves().map((l) => l.employeeId)).size);

  protected readonly counts = computed(() => {
    const c: Record<HolidayScope, number> = { NATIONAL: 0, REGIONAL: 0, LOCAL: 0 };
    for (const h of this.holidays()) c[h.scope]++;
    return c;
  });

  ngOnInit(): void {
    this.service.companyLocation().subscribe({
      next: (m) => {
        this.municipality.set(m);
        this.load();
      },
      error: () => this.load(),
    });
  }

  protected changeYear(delta: number): void {
    this.year.update((y) => y + delta);
    this.newDate.set('');
    this.load();
  }

  protected onPicked(m: Municipality): void {
    this.service.setCompanyLocation(m.code).subscribe({
      next: (saved) => {
        this.municipality.set(saved);
        this.load();
      },
      error: () => this.error.set('No se ha podido guardar la ubicación'),
    });
  }

  protected selectDay(iso: string): void {
    if (this.municipality()) this.newDate.set(iso);
  }

  protected addLocal(): void {
    const m = this.municipality();
    const date = this.newDate();
    const name = this.newName().trim();
    if (!m || !date || !name) {
      this.formError.set('Indica la fecha y el nombre del festivo');
      return;
    }
    this.service.addLocalHoliday(m.code, date, name).subscribe({
      next: () => {
        this.newDate.set('');
        this.newName.set('');
        this.formError.set(null);
        this.load();
      },
      error: (err) => this.formError.set(err?.error?.detail ?? 'No se ha podido añadir el festivo'),
    });
  }

  protected deleteLocal(h: Holiday): void {
    if (h.id === null) return;
    this.service.deleteLocalHoliday(h.id).subscribe({
      next: () => this.load(),
      error: () => this.error.set('No se ha podido borrar el festivo'),
    });
  }

  private load(): void {
    this.leaves.teamLeaves(this.year()).subscribe({
      next: (list) => this.teamLeaves.set(list),
      error: () => this.teamLeaves.set([]),
    });
    this.loading.set(true);
    this.service.holidays(this.year(), this.municipality()?.code).subscribe({
      next: (holidays) => {
        this.holidays.set(holidays);
        this.error.set(null);
        this.loading.set(false);
      },
      error: (err) => {
        this.holidays.set([]);
        this.error.set(
          err?.error?.detail ??
            'No se han podido cargar los festivos: no se puede conectar con el servidor. Comprueba que el backend está arrancado.',
        );
        this.loading.set(false);
      },
    });
  }
}
