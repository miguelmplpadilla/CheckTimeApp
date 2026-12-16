import { TestBed, ComponentFixture } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TimeClock } from './time-clock';
import { ClockEvent, ClockStatus } from './clock.service';

describe('TimeClock', () => {
  let fixture: ComponentFixture<TimeClock>;
  let http: HttpTestingController;

  const status = (s: Partial<ClockStatus>): ClockStatus => ({
    state: 'IDLE', workedMillis: 0, pauseMillis: 0, ...s,
  });
  const el = () => fixture.nativeElement as HTMLElement;
  const q = (id: string) => el().querySelector<HTMLButtonElement>(`[data-testid="${id}"]`);

  /** Responde a una accion del reloj y a la recarga del historial que la sigue. */
  async function respond(url: string, s: ClockStatus, history: ClockEvent[] = []) {
    http.expectOne(url).flush(s);
    http.expectOne('/api/clock/history').flush(history);
    await fixture.whenStable();
  }

  async function init(initial: ClockStatus, history: ClockEvent[] = []) {
    fixture = TestBed.createComponent(TimeClock);
    fixture.detectChanges();
    await respond('/api/clock', initial, history);
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [TimeClock],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('al principio solo muestra el boton de play', async () => {
    await init(status({ state: 'IDLE' }));
    expect(q('primary')?.getAttribute('aria-label')).toBe('Fichar');
    expect(q('stop')).toBeNull();
    expect(el().querySelector('[data-testid="worked"]')?.textContent).toContain('00:00:00');
    expect(q('history')?.textContent).toContain('Aún no hay fichajes');
  });

  it('al pulsar play se convierte en pausa y aparece parar', async () => {
    await init(status({ state: 'IDLE' }));
    q('primary')!.click();
    await respond('/api/clock/start', status({ state: 'WORKING', workedMillis: 3_723_000 }));

    expect(q('primary')?.getAttribute('aria-label')).toBe('Pausar');
    expect(q('stop')).not.toBeNull();
    expect(el().querySelector('[data-testid="worked"]')?.textContent).toContain('01:02:03');
  });

  it('en pausa muestra el contador de pausa y play para reanudar', async () => {
    await init(status({ state: 'WORKING' }));
    q('primary')!.click();
    await respond('/api/clock/pause', status({ state: 'PAUSED', pauseMillis: 65_000 }));

    expect(q('primary')?.getAttribute('aria-label')).toBe('Reanudar');
    expect(q('stop')).not.toBeNull();
    expect(el().querySelector('[data-testid="pause"]')?.textContent).toContain('00:01:05');

    q('primary')!.click();
    await respond('/api/clock/resume', status({ state: 'WORKING' }));
    expect(q('primary')?.getAttribute('aria-label')).toBe('Pausar');
  });

  it('al parar vuelve a mostrar solo play', async () => {
    await init(status({ state: 'PAUSED' }));
    q('stop')!.click();
    await respond('/api/clock/stop', status({ state: 'STOPPED' }));

    expect(q('primary')?.getAttribute('aria-label')).toBe('Fichar');
    expect(q('stop')).toBeNull();
  });

  it('tras reiniciar despues de parar vuelve al estado normal con pausa y parar', async () => {
    await init(status({ state: 'STOPPED' }));
    q('primary')!.click();
    await respond('/api/clock/start', status({ state: 'WORKING' }));

    expect(q('primary')?.getAttribute('aria-label')).toBe('Pausar');
    expect(q('stop')).not.toBeNull();
  });

  it('muestra el historial actualizado tras cada accion', async () => {
    await init(status({ state: 'IDLE' }));
    q('primary')!.click();
    await respond('/api/clock/start', status({ state: 'WORKING' }), [
      { type: 'CLOCK_IN', at: '2026-12-11T08:00:00Z', endedAt: null, durationMillis: 0 },
    ]);
    expect(q('history')?.querySelectorAll('li').length).toBe(1);
    expect(q('history')?.textContent).toContain('Entrada');

    q('primary')!.click();
    await respond('/api/clock/pause', status({ state: 'PAUSED' }), [
      { type: 'PAUSE_START', at: '2026-12-11T09:00:00Z', endedAt: null, durationMillis: 5_000 },
      { type: 'CLOCK_IN', at: '2026-12-11T08:00:00Z', endedAt: '2026-12-11T09:00:00Z', durationMillis: 3_600_000 },
    ]);
    const items = q('history')!.querySelectorAll('li');
    expect(items.length).toBe(2);
    expect(items[0].textContent).toContain('Inicio de pausa');
    expect(items[0].textContent).toContain('En pausa 5s');
    expect(items[0].textContent).toContain('en curso');
    expect(items[1].textContent).toContain('Trabajando 1h 00m 00s');
    expect(items[1].textContent).not.toContain('en curso');
  });

  it('la ultima salida no muestra duracion', async () => {
    await init(status({ state: 'STOPPED' }), [
      { type: 'CLOCK_OUT', at: '2026-12-11T10:00:00Z', endedAt: null, durationMillis: null },
      { type: 'CLOCK_IN', at: '2026-12-11T08:00:00Z', endedAt: '2026-12-11T10:00:00Z', durationMillis: 7_200_000 },
    ]);
    const items = q('history')!.querySelectorAll('li');
    expect(items[0].querySelector('[data-testid="duration"]')).toBeNull();
    expect(items[1].textContent).toContain('Trabajando 2h 00m 00s');
  });
});
