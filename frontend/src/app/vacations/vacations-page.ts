import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Holiday, HolidayService, Municipality } from '../calendar/holiday.service';
import { DayMark, YearCalendar } from '../shared/year-calendar';
import { isWeekend, parseIso } from '../shared/dates';
import {
  LEAVE_STATUS_LABELS,
  LEAVE_TYPE_LABELS,
  LEAVE_TYPES,
  LeaveRequest,
  LeaveService,
  LeaveType,
} from './leave.service';
import { LeaveRequestDialog } from './leave-request-dialog';

@Component({
  selector: 'app-vacations-page',
  imports: [DatePipe, YearCalendar, LeaveRequestDialog],
  templateUrl: './vacations-page.html',
  styleUrl: './vacations-page.scss',
})
export class VacationsPage implements OnInit {
  private readonly holidaysApi = inject(HolidayService);
  private readonly leaves = inject(LeaveService);

  protected readonly leaveTypes = LEAVE_TYPES;
  protected readonly typeLabels = LEAVE_TYPE_LABELS;
  protected readonly statusLabels = LEAVE_STATUS_LABELS;

  protected readonly year = signal(new Date().getFullYear());
  protected readonly municipality = signal<Municipality | null>(null);
  protected readonly holidays = signal<Holiday[]>([]);
  protected readonly requests = signal<LeaveRequest[]>([]);

  /** Siempre empieza en Vacaciones. */
  protected readonly selectedType = signal<LeaveType>('VACATION');
  protected readonly approverName = signal('tu responsable');
  protected readonly dialogOpen = signal(false);
  protected readonly notice = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  /** Dias laborables de cada solicitud, marcados en el calendario. */
  protected readonly marks = computed(() => {
    const holidayDates = new Set(this.holidays().map((h) => h.date));
    const marks = new Map<string, DayMark>();
    for (const r of this.requests()) {
      if (r.status === 'REJECTED') continue;
      const label = `${LEAVE_TYPE_LABELS[r.type]} (${LEAVE_STATUS_LABELS[r.status].toLowerCase()})`;
      for (let d = parseIso(r.startDate); d <= parseIso(r.endDate); d.setDate(d.getDate() + 1)) {
        const iso = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
        if (!isWeekend(d) && !holidayDates.has(iso)) {
          marks.set(iso, { cssClass: `leave-${r.status}`, label });
        }
      }
    }
    return marks;
  });

  protected readonly pendingDays = computed(() =>
    this.requests().filter((r) => r.status === 'PENDING').reduce((sum, r) => sum + r.workingDays, 0),
  );

  ngOnInit(): void {
    this.leaves.approver().subscribe({ next: (a) => this.approverName.set(a.name), error: () => {} });
    this.holidaysApi.companyLocation().subscribe({
      next: (m) => {
        this.municipality.set(m);
        this.load();
      },
      error: () => this.load(),
    });
  }

  protected changeYear(delta: number): void {
    this.year.update((y) => y + delta);
    this.load();
  }

  protected openDialog(): void {
    this.notice.set(null);
    this.dialogOpen.set(true);
  }

  protected onCreated(request: LeaveRequest): void {
    this.dialogOpen.set(false);
    this.selectedType.set('VACATION');
    const approver = request.approverName ?? this.approverName();
    this.notice.set(
      `Solicitud enviada: ${request.workingDays} ${request.workingDays === 1 ? 'día' : 'días'} de ` +
        `${LEAVE_TYPE_LABELS[request.type].toLowerCase()}. Queda pendiente hasta que ${approver} la apruebe. ` +
        `Si no te la acepta, contacta con ${approver}.`,
    );
    this.year.set(parseIso(request.startDate).getFullYear());
    this.load();
  }

  private load(): void {
    const year = this.year();
    this.holidaysApi.holidays(year, this.municipality()?.code).subscribe({
      next: (h) => this.holidays.set(h),
      error: (err) => this.error.set(err?.error?.detail ?? 'No se han podido cargar los festivos'),
    });
    this.leaves.list(year).subscribe({
      next: (r) => {
        this.requests.set(r);
        this.error.set(null);
      },
      error: () =>
        this.error.set('No se pueden cargar tus solicitudes: no se puede conectar con el servidor.'),
    });
  }
}
