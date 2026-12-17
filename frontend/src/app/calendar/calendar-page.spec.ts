import { TestBed, ComponentFixture } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CalendarPage } from './calendar-page';
import { Holiday, Municipality } from './holiday.service';
import { TeamLeave } from '../vacations/leave.service';

const MADRID: Municipality = {
  code: '28079', name: 'Madrid', province: 'Madrid', community: 'Comunidad de Madrid', regionCode: 'ES-MD',
};
const SEVILLA: Municipality = {
  code: '41091', name: 'Sevilla', province: 'Sevilla', community: 'Andalucía', regionCode: 'ES-AN',
};

describe('CalendarPage', () => {
  let fixture: ComponentFixture<CalendarPage>;
  let http: HttpTestingController;
  const year = new Date().getFullYear();
  const el = () => fixture.nativeElement as HTMLElement;
  const day = (iso: string) => el().querySelector<HTMLButtonElement>(`[data-date="${iso}"]`)!;

  const holidays = (y: number): Holiday[] => [
    { date: `${y}-01-01`, name: 'Año Nuevo', scope: 'NATIONAL', id: null },
    { date: `${y}-05-02`, name: 'Fiesta de la Comunidad de Madrid', scope: 'REGIONAL', id: null },
    { date: `${y}-05-15`, name: 'San Isidro', scope: 'LOCAL', id: '7' },
  ];

  /** Cada carga del año pide tambien las vacaciones del equipo. */
  function flushTeam(y: number, leaves: TeamLeave[] = []) {
    http.expectOne(`/api/leave-requests/team?year=${y}`).flush(leaves);
  }

  async function init(location: Municipality | null, leaves: TeamLeave[] = []) {
    fixture = TestBed.createComponent(CalendarPage);
    fixture.detectChanges();
    const loc = http.expectOne('/api/company/location');
    if (location) loc.flush(location); else loc.flush(null, { status: 204, statusText: 'No Content' });
    const url = location ? `/api/holidays?year=${year}&municipality=${location.code}` : `/api/holidays?year=${year}`;
    flushTeam(year, leaves);
    http.expectOne(url).flush(location ? holidays(year) : holidays(year).slice(0, 1));
    await fixture.whenStable();
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [CalendarPage],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('muestra los 12 meses del año actual', async () => {
    await init(MADRID);
    expect(el().querySelector('[data-testid="year"]')?.textContent).toBe(String(year));
    expect(el().querySelectorAll('.month').length).toBe(12);
    expect(el().querySelectorAll('.day').length).toBe(new Date(year, 1, 29).getDate() === 29 ? 366 : 365);
  });

  it('colorea los festivos segun su ambito', async () => {
    await init(MADRID);
    expect(day(`${year}-01-01`).classList).toContain('NATIONAL');
    expect(day(`${year}-05-02`).classList).toContain('REGIONAL');
    expect(day(`${year}-05-15`).classList).toContain('LOCAL');
    expect(day(`${year}-05-15`).getAttribute('aria-label')).toContain('San Isidro (Local)');
    expect(day(`${year}-03-10`).classList).not.toContain('NATIONAL');
    expect(el().querySelector('[data-testid="current-municipality"]')?.textContent).toContain('Madrid');
  });

  it('sin ubicacion muestra solo los nacionales y pide elegir municipio', async () => {
    await init(null);
    expect(el().textContent).toContain('Elige el municipio');
    expect(el().querySelector('form.add-local')).toBeNull();
  });

  it('cambia de año', async () => {
    await init(MADRID);
    el().querySelector<HTMLButtonElement>('[aria-label="Año siguiente"]')!.click();
    flushTeam(year + 1);
    http.expectOne(`/api/holidays?year=${year + 1}&municipality=28079`).flush(holidays(year + 1));
    await fixture.whenStable();
    expect(el().querySelector('[data-testid="year"]')?.textContent).toBe(String(year + 1));
    expect(day(`${year + 1}-01-01`).classList).toContain('NATIONAL');
  });

  it('busca un municipio y lo guarda como ubicacion de la empresa', async () => {
    await init(MADRID);
    vi.useFakeTimers();
    try {
      const input = el().querySelector<HTMLInputElement>('#municipality-search')!;
      input.value = 'sevi';
      input.dispatchEvent(new Event('input'));
      vi.advanceTimersByTime(250);
      http.expectOne('/api/municipalities?q=sevi').flush([SEVILLA]);
      fixture.detectChanges();

      el().querySelector<HTMLElement>('[data-testid="municipality-results"] li')!.click();
      const put = http.expectOne('/api/company/location');
      expect(put.request.method).toBe('PUT');
      expect(put.request.body).toEqual({ municipalityCode: '41091' });
      put.flush(SEVILLA);
      flushTeam(year);
      http.expectOne(`/api/holidays?year=${year}&municipality=41091`).flush([]);
      fixture.detectChanges();
      expect(el().querySelector('[data-testid="current-municipality"]')?.textContent).toContain('Sevilla');
    } finally {
      vi.useRealTimers();
    }
  });

  it('si el servidor no responde lo indica en vez de decir "sin resultados"', async () => {
    await init(MADRID);
    vi.useFakeTimers();
    try {
      const input = el().querySelector<HTMLInputElement>('#municipality-search')!;
      input.value = 'valencia';
      input.dispatchEvent(new Event('input'));
      vi.advanceTimersByTime(250);
      http.expectOne('/api/municipalities?q=valencia').flush('', { status: 504, statusText: 'Gateway Timeout' });
      fixture.detectChanges();
      const results = el().querySelector('[data-testid="municipality-results"]')!.textContent!;
      expect(results).toContain('No se puede conectar con el servidor');
      expect(results).not.toContain('Sin resultados');
    } finally {
      vi.useRealTimers();
    }
  });

  it('si fallan los festivos muestra un aviso', async () => {
    fixture = TestBed.createComponent(CalendarPage);
    fixture.detectChanges();
    http.expectOne('/api/company/location').flush(MADRID);
    flushTeam(year);
    http.expectOne(`/api/holidays?year=${year}&municipality=28079`).flush('', { status: 504, statusText: 'Gateway Timeout' });
    await fixture.whenStable();
    expect(el().querySelector('[role="alert"]')?.textContent).toContain('Comprueba que el backend está arrancado');
  });

  it('añade un festivo local pulsando un dia', async () => {
    await init(MADRID);
    day(`${year}-06-10`).click();
    await fixture.whenStable();
    const name = el().querySelector<HTMLInputElement>('input[aria-label="Nombre del festivo"]')!;
    name.value = 'Fiesta patronal';
    name.dispatchEvent(new Event('input'));
    el().querySelector<HTMLFormElement>('form.add-local')!.dispatchEvent(new Event('submit'));

    const post = http.expectOne('/api/holidays/local');
    expect(post.request.body).toEqual({ municipalityCode: '28079', date: `${year}-06-10`, name: 'Fiesta patronal' });
    post.flush({ date: `${year}-06-10`, name: 'Fiesta patronal', scope: 'LOCAL', id: '8' });
    flushTeam(year);
    http.expectOne(`/api/holidays?year=${year}&municipality=28079`).flush(holidays(year));
    await fixture.whenStable();
  });

  /** Primer lunes de junio del año, para tener dias laborables seguros. */
  function firstMondayOfJune(y: number): number {
    for (let d = 1; d <= 7; d++) if (new Date(y, 5, d).getDay() === 1) return d;
    return 1;
  }

  it('muestra mis vacaciones y las de mis compañeros, y al pasar el raton dice de quien son', async () => {
    const mon = firstMondayOfJune(year);
    const iso = (d: number) => `${year}-06-${String(d).padStart(2, '0')}`;
    await init(MADRID, [
      { id: '1', type: 'VACATION', startDate: iso(mon), endDate: iso(mon + 6), status: 'APPROVED',
        employeeId: '2', employeeName: 'Lucía Ferrer', mine: false },
      { id: '2', type: 'PERSONAL', startDate: iso(mon + 1), endDate: iso(mon + 1), status: 'PENDING',
        employeeId: '1', employeeName: 'Miguel Pérez', mine: true },
    ]);

    // Lunes: solo Lucia. Martes: Lucia y yo. Sabado: no se marca (fin de semana)
    expect(day(iso(mon)).classList).toContain('team-leave');
    expect(day(iso(mon)).classList).not.toContain('mine');
    expect(day(iso(mon + 1)).classList).toContain('mine');
    expect(day(iso(mon + 5)).classList).not.toContain('team-leave');
    expect(el().textContent).toContain('Vacaciones del equipo (2 personas)');

    day(iso(mon + 1)).dispatchEvent(new MouseEvent('mouseenter'));
    await fixture.whenStable();
    const tooltip = el().querySelector('[data-testid="day-tooltip"]')!.textContent!;
    expect(tooltip).toContain('De vacaciones (2 personas)');
    expect(tooltip).toContain('Lucía Ferrer · Vacaciones (aprobada)');
    expect(tooltip).toContain('Tú · Días personales (pendiente)');

    day(iso(mon + 1)).dispatchEvent(new MouseEvent('mouseleave'));
    await fixture.whenStable();
    expect(el().querySelector('[data-testid="day-tooltip"]')).toBeNull();
  });

  it('al pasar el raton por un festivo dice de que es', async () => {
    await init(MADRID);
    day(`${year}-05-02`).dispatchEvent(new MouseEvent('mouseenter'));
    await fixture.whenStable();
    const tooltip = el().querySelector('[data-testid="day-tooltip"]')!.textContent!;
    expect(tooltip).toContain('Fiesta de la Comunidad de Madrid');
    expect(tooltip).toContain('Festivo autonómico');

    // Un dia normal no muestra nada
    day(`${year}-03-10`).dispatchEvent(new MouseEvent('mouseenter'));
    await fixture.whenStable();
    expect(el().querySelector('[data-testid="day-tooltip"]')).toBeNull();
  });
});
