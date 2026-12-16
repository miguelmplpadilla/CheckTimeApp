import { Component, ElementRef, OnInit, computed, inject, input, output, signal, viewChild } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HolidayService } from '../calendar/holiday.service';
import { MiniCalendar } from '../shared/mini-calendar';
import { addDays, datesBetween, todayIso } from '../shared/dates';
import { LEAVE_TYPE_LABELS, LeaveRequest, LeaveService, LeaveType, WorkingDays } from './leave.service';

type Field = 'start' | 'end';

/** Modal para elegir el periodo de dias libres y enviar la solicitud. */
@Component({
  selector: 'app-leave-request-dialog',
  imports: [DatePipe, MiniCalendar],
  templateUrl: './leave-request-dialog.html',
  styleUrl: './leave-request-dialog.scss',
  host: { '(document:keydown.escape)': 'close()' },
})
export class LeaveRequestDialog implements OnInit {
  private readonly leaves = inject(LeaveService);
  private readonly holidaysApi = inject(HolidayService);

  readonly type = input.required<LeaveType>();
  /** Municipio de la empresa, para marcar sus festivos en el calendario pequeño. */
  readonly municipalityCode = input<string | null>(null);
  /** Quien tiene que aprobar la solicitud. */
  readonly approverName = input('tu responsable');

  readonly closed = output<void>();
  readonly created = output<LeaveRequest>();

  protected readonly typeLabels = LEAVE_TYPE_LABELS;
  protected readonly today = todayIso();
  /** Las bajas por enfermedad se pueden registrar con fechas pasadas; el resto, desde hoy. */
  protected readonly minStart = computed(() => (this.type() === 'SICK' ? null : this.today));

  protected readonly start = signal<string | null>(null);
  protected readonly end = signal<string | null>(null);
  /** Que calendario pequeño esta abierto. */
  protected readonly open = signal<Field | null>('start');

  protected readonly maxMessage = 500;
  protected readonly message = signal('');

  protected readonly summary = signal<WorkingDays | null>(null);
  protected readonly calculating = signal(false);
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);

  private readonly holidayDatesByYear = signal(new Map<number, string[]>());
  protected readonly holidayDates = computed(() => new Set([...this.holidayDatesByYear().values()].flat()));

  /** Dias ya pedidos (solicitudes pendientes o aprobadas), por año cargado. */
  private readonly blockedByYear = signal(new Map<number, string[]>());
  protected readonly blockedDates = computed(() => new Set([...this.blockedByYear().values()].flat()));

  /** El fin no puede pasar del dia anterior a la siguiente solicitud que ya exista. */
  protected readonly endMax = computed(() => {
    const start = this.start();
    if (!start) return null;
    const nextBlocked = [...this.blockedDates()].filter((d) => d > start).sort()[0];
    return nextBlocked ? addDays(nextBlocked, -1) : null;
  });

  private readonly firstField = viewChild<ElementRef<HTMLButtonElement>>('startButton');

  protected readonly canSubmit = computed(
    () => !!this.start() && !!this.end() && (this.summary()?.workingDays ?? 0) > 0 && !this.submitting(),
  );

  ngOnInit(): void {
    queueMicrotask(() => this.firstField()?.nativeElement.focus());
  }

  protected toggle(field: Field): void {
    this.open.update((f) => (f === field ? null : field));
  }

  protected pick(field: Field, iso: string): void {
    if (field === 'start') {
      this.start.set(iso);
      const end = this.end();
      const max = this.endMax();
      if (end && (end < iso || (max !== null && end > max))) this.end.set(null);
      this.open.set(this.end() ? null : 'end');
    } else {
      this.end.set(iso);
      this.open.set(null);
    }
    this.recalculate();
  }

  /** Carga los festivos y los dias ya pedidos del año que se esta mostrando en el calendario pequeño. */
  protected loadYear(year: number): void {
    if (this.holidayDatesByYear().has(year)) return;
    this.holidayDatesByYear.update((m) => new Map(m).set(year, []));
    this.holidaysApi.holidays(year, this.municipalityCode()).subscribe({
      next: (list) => this.holidayDatesByYear.update((m) => new Map(m).set(year, list.map((h) => h.date))),
      error: () => {},
    });
    this.leaves.list(year).subscribe({
      next: (requests) => {
        const dates = requests
          .filter((r) => r.status !== 'REJECTED')
          .flatMap((r) => datesBetween(r.startDate, r.endDate));
        this.blockedByYear.update((m) => new Map(m).set(year, dates));
      },
      error: () => {},
    });
  }

  protected submit(): void {
    const start = this.start();
    const end = this.end();
    if (!this.canSubmit() || !start || !end) return;
    this.submitting.set(true);
    const message = this.message().trim() || null;
    this.leaves.create(this.type(), start, end, message).subscribe({
      next: (request) => {
        this.submitting.set(false);
        this.created.emit(request);
      },
      error: (err) => {
        this.submitting.set(false);
        this.error.set(err?.error?.detail ?? 'No se ha podido enviar la solicitud');
      },
    });
  }

  protected close(): void {
    this.closed.emit();
  }

  private recalculate(): void {
    const start = this.start();
    const end = this.end();
    this.summary.set(null);
    this.error.set(null);
    if (!start || !end) return;
    this.calculating.set(true);
    this.leaves.workingDays(start, end).subscribe({
      next: (summary) => {
        this.summary.set(summary);
        this.calculating.set(false);
        if (summary.workingDays === 0) this.error.set('El periodo elegido no incluye ningún día laborable');
      },
      error: (err) => {
        this.calculating.set(false);
        this.error.set(err?.error?.detail ?? 'No se han podido calcular los días');
      },
    });
  }
}
