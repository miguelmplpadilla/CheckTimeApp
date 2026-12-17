import { TestBed, ComponentFixture } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { VacationsPage } from './vacations-page';
import { LeaveRequest } from './leave.service';
import { Municipality } from '../calendar/holiday.service';
import { isoDate } from '../shared/dates';

const VALENCIA: Municipality = {
  code: '46250', name: 'València', province: 'Valencia/València', community: 'Comunitat Valenciana', regionCode: 'ES-VC',
};

describe('VacationsPage', () => {
  let fixture: ComponentFixture<VacationsPage>;
  let http: HttpTestingController;
  const year = new Date().getFullYear();
  const next = year + 1; // fechas futuras, para que el calendario pequeño las permita
  const el = () => fixture.nativeElement as HTMLElement;
  const q = <T extends HTMLElement = HTMLElement>(sel: string) => el().querySelector<T>(sel);

  const pending: LeaveRequest = {
    id: '1', type: 'VACATION', startDate: `${year}-08-03`, endDate: `${year}-08-07`,
    workingDays: 5, status: 'PENDING', createdAt: `${year}-01-10T10:00:00Z`,
    message: null, approverName: 'Ana García',
  };

  /**
   * Responde a las cargas del calendario pequeño (festivos y solicitudes de cada año que se muestra).
   * `existing` son las solicitudes que ya tiene el empleado.
   */
  function flushHolidays(existing: LeaveRequest[] = []) {
    http.match((r) => r.url === '/api/holidays').forEach((r: TestRequest) => r.flush([]));
    http.match((r) => r.url === '/api/leave-requests' && r.method === 'GET').forEach((r: TestRequest) => {
      const year = Number(r.request.params.get('year'));
      r.flush(existing.filter((x) => x.startDate.startsWith(String(year)) || x.endDate.startsWith(String(year))));
    });
  }

  async function init(requests: LeaveRequest[] = []) {
    fixture = TestBed.createComponent(VacationsPage);
    fixture.detectChanges();
    http.expectOne('/api/leave-requests/approver').flush({ name: 'Ana García' });
    http.expectOne('/api/company/location').flush(VALENCIA);
    http.expectOne(`/api/holidays?year=${year}&municipality=46250`).flush([
      { date: `${year}-08-15`, name: 'Asunción', scope: 'NATIONAL', id: null },
    ]);
    http.expectOne(`/api/leave-requests?year=${year}`).flush(requests);
    await fixture.whenStable();
  }

  async function chooseType(value: string) {
    const select = q<HTMLSelectElement>('[data-testid="leave-type"]')!;
    select.value = value;
    select.dispatchEvent(new Event('change'));
    await fixture.whenStable();
  }

  /** Navega en el calendario pequeño hasta el mes de la fecha. */
  async function goToInMini(iso: string, existing: LeaveRequest[] = []) {
    for (let i = 0; i < 24 && !q(`[data-testid="mini-calendar"] [data-date="${iso}"]`); i++) {
      q<HTMLButtonElement>('[data-testid="mini-calendar"] [aria-label="Mes siguiente"]')!.click();
      await fixture.whenStable();
      flushHolidays(existing);
      await fixture.whenStable();
    }
    return q<HTMLButtonElement>(`[data-testid="mini-calendar"] [data-date="${iso}"]`)!;
  }

  async function pickInMini(iso: string, existing: LeaveRequest[] = []) {
    (await goToInMini(iso, existing)).click();
    await fixture.whenStable();
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [VacationsPage],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    flushHolidays();
    http.verify();
  });

  it('muestra el calendario compacto y el desplegable con Vacaciones seleccionado de base', async () => {
    await init();
    expect(q('app-year-calendar')?.classList).toContain('compact');
    expect(el().querySelectorAll('.month').length).toBe(12);
    const select = q<HTMLSelectElement>('[data-testid="leave-type"]')!;
    const options = Array.from(select.options).map((o) => o.textContent?.trim());
    expect(options).toEqual(['Vacaciones', 'Días personales', 'Mudanza', 'Enfermedad']);
    expect(select.value).toBe('VACATION');
    expect(q<HTMLButtonElement>('[data-testid="open-dialog"]')!.disabled).toBe(false);
  });

  it('marca las solicitudes pendientes en el calendario sin contar festivos ni fines de semana', async () => {
    await init([{ ...pending, startDate: `${year}-08-14`, endDate: `${year}-08-17`, workingDays: 2 }]);
    const cls = (d: number) => q(`[data-date="${isoDate(year, 7, d)}"]`)!.className;
    const weekday = (d: number) => new Date(year, 7, d).getDay();
    for (const d of [14, 15, 16, 17]) {
      const shouldMark = weekday(d) !== 0 && weekday(d) !== 6 && d !== 15;
      expect(cls(d).includes('leave-PENDING')).toBe(shouldMark);
    }
    expect(q('[data-testid="requests"]')!.textContent).toContain('Pendiente');
  });

  it('pide dias libres: modal, dos calendarios pequeños, total, mensaje y queda pendiente', async () => {
    await init();
    await chooseType('PERSONAL');
    await chooseType('VACATION');
    q<HTMLButtonElement>('[data-testid="open-dialog"]')!.click();
    await fixture.whenStable();
    flushHolidays();
    expect(q('[data-testid="leave-dialog"]')).not.toBeNull();

    // El calendario de "Desde" se abre solo
    await pickInMini(`${next}-03-16`);
    flushHolidays();
    // Tras elegir el inicio se abre el de "Hasta"
    await pickInMini(`${next}-03-27`);

    const calc = http.expectOne(`/api/leave-requests/working-days?start=${next}-03-16&end=${next}-03-27`);
    calc.flush({ calendarDays: 12, workingDays: 9, weekendDays: 2, holidayDays: 1 });
    await fixture.whenStable();
    const summary = q('[data-testid="summary"]')!.textContent!;
    expect(summary).toContain('9 días laborables');
    expect(summary).toContain('2 de fin de semana');
    expect(summary).toContain('1 festivo');

    // Quien aprueba y recordatorio de contactar si no se acepta
    const info = q('[data-testid="approver-info"]')!.textContent!;
    expect(info).toContain('Ana García');
    expect(info).toContain('Si no te la acepta, contacta con Ana García');

    const message = q<HTMLTextAreaElement>('[data-testid="message"]')!;
    message.value = '  Viaje familiar  ';
    message.dispatchEvent(new Event('input'));
    await fixture.whenStable();

    q<HTMLButtonElement>('[data-testid="submit"]')!.click();
    const post = http.expectOne('/api/leave-requests');
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual({
      type: 'VACATION', startDate: `${next}-03-16`, endDate: `${next}-03-27`, message: 'Viaje familiar',
    });
    const created: LeaveRequest = {
      id: '2', type: 'VACATION', startDate: `${next}-03-16`, endDate: `${next}-03-27`,
      workingDays: 9, status: 'PENDING', createdAt: '', message: 'Viaje familiar', approverName: 'Ana García',
    };
    post.flush(created);
    await fixture.whenStable();

    // Se cierra el modal, se muestra el aviso y se recarga el año de la solicitud
    expect(q('[data-testid="leave-dialog"]')).toBeNull();
    const notice = q('[role="status"]')!.textContent!;
    expect(notice).toContain('pendiente hasta que Ana García la apruebe');
    expect(notice).toContain('Si no te la acepta, contacta con Ana García');
    http.expectOne(`/api/holidays?year=${next}&municipality=46250`).flush([]);
    http.expectOne(`/api/leave-requests?year=${next}`).flush([created]);
    await fixture.whenStable();
    const list = q('[data-testid="requests"]')!.textContent!;
    expect(list).toContain('Pendiente');
    expect(list).toContain('Viaje familiar');
    expect(list).toContain('La tiene que aprobar Ana García');
    expect(q('[data-testid="year"]')!.textContent).toBe(String(next));
    // Despues de pedir, el desplegable vuelve a Vacaciones
    expect(q<HTMLSelectElement>('[data-testid="leave-type"]')!.value).toBe('VACATION');
  });

  it('sin mensaje envia null', async () => {
    await init();
    q<HTMLButtonElement>('[data-testid="open-dialog"]')!.click();
    await fixture.whenStable();
    flushHolidays();
    await pickInMini(`${next}-06-01`);
    flushHolidays();
    await pickInMini(`${next}-06-02`);
    http.expectOne(`/api/leave-requests/working-days?start=${next}-06-01&end=${next}-06-02`)
      .flush({ calendarDays: 2, workingDays: 2, weekendDays: 0, holidayDays: 0 });
    await fixture.whenStable();
    q<HTMLButtonElement>('[data-testid="submit"]')!.click();
    const post = http.expectOne('/api/leave-requests');
    expect(post.request.body.type).toBe('VACATION');
    expect(post.request.body.message).toBeNull();
    post.flush({ ...pending, id: '3' });
    await fixture.whenStable();
    http.match(() => true).forEach((r) => r.flush([]));
  });

  it('no deja elegir un fin anterior al inicio y no permite solicitar sin dias laborables', async () => {
    await init();
    await chooseType('PERSONAL');
    q<HTMLButtonElement>('[data-testid="open-dialog"]')!.click();
    await fixture.whenStable();
    flushHolidays();
    await pickInMini(`${next}-05-15`);
    flushHolidays();
    expect(q<HTMLButtonElement>(`[data-testid="mini-calendar"] [data-date="${next}-05-14"]`)!.disabled).toBe(true);

    await pickInMini(`${next}-05-16`);
    http.expectOne(`/api/leave-requests/working-days?start=${next}-05-15&end=${next}-05-16`)
      .flush({ calendarDays: 2, workingDays: 0, weekendDays: 2, holidayDays: 0 });
    await fixture.whenStable();
    expect(q('[data-testid="leave-dialog"] [role="alert"]')!.textContent).toContain('ningún día laborable');
    expect(q<HTMLButtonElement>('[data-testid="submit"]')!.disabled).toBe(true);
  });

  it('los dias ya pedidos no se pueden volver a seleccionar', async () => {
    const existing: LeaveRequest = {
      ...pending, id: '9', startDate: `${next}-04-13`, endDate: `${next}-04-17`, workingDays: 5,
    };
    const rejected: LeaveRequest = {
      ...pending, id: '10', startDate: `${next}-04-27`, endDate: `${next}-04-28`, workingDays: 2, status: 'REJECTED',
    };
    const all = [existing, rejected];
    await init();
    q<HTMLButtonElement>('[data-testid="open-dialog"]')!.click();
    await fixture.whenStable();
    flushHolidays(all);
    await fixture.whenStable();

    // En "Desde" los dias de la solicitud pendiente estan bloqueados; los de la rechazada no
    const blockedDay = await goToInMini(`${next}-04-15`, all);
    expect(blockedDay.disabled).toBe(true);
    expect(blockedDay.classList).toContain('blocked');
    expect(q<HTMLButtonElement>(`[data-testid="mini-calendar"] [data-date="${next}-04-27"]`)!.disabled).toBe(false);

    // Si empiezo antes, el fin no puede llegar a la solicitud existente
    await pickInMini(`${next}-04-06`, all);
    expect(q<HTMLButtonElement>(`[data-testid="mini-calendar"] [data-date="${next}-04-12"]`)!.disabled).toBe(false);
    expect(q<HTMLButtonElement>(`[data-testid="mini-calendar"] [data-date="${next}-04-13"]`)!.disabled).toBe(true);
    // Tampoco despues de ella (el periodo la incluiria)
    expect(q<HTMLButtonElement>(`[data-testid="mini-calendar"] [data-date="${next}-04-20"]`)!.disabled).toBe(true);
  });

  it('el modal se cierra con cancelar', async () => {
    await init();
    await chooseType('MOVING');
    q<HTMLButtonElement>('[data-testid="open-dialog"]')!.click();
    await fixture.whenStable();
    flushHolidays();
    expect(q('[data-testid="leave-dialog"] h2')!.textContent).toContain('mudanza');
    Array.from(el().querySelectorAll<HTMLButtonElement>('[data-testid="leave-dialog"] footer button'))
      .find((b) => b.textContent?.includes('Cancelar'))!.click();
    await fixture.whenStable();
    expect(q('[data-testid="leave-dialog"]')).toBeNull();
  });
});
