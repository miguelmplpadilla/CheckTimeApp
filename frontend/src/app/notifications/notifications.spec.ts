import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Notifications } from './notifications';

describe('Notifications', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Notifications],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  async function render(body: object) {
    const fixture = TestBed.createComponent(Notifications);
    fixture.detectChanges();
    http.expectOne('/api/notifications').flush(body);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('muestra el titulo, los proximos eventos y los avisos', async () => {
    const el = await render({
      upcomingEvents: [
        { id: '1', type: 'EVENT', title: 'Reunión de equipo', message: 'Sala 2', date: '2026-12-11T12:00:00Z' },
      ],
      notices: [
        { id: '2', type: 'NOTICE', title: 'Recuerda fichar', message: null, date: '2026-12-11T08:00:00Z' },
      ],
    });
    expect(el.querySelector('h2')?.textContent).toBe('Notificaciones');
    expect(el.querySelector('[data-testid="events"]')?.textContent).toContain('Reunión de equipo');
    expect(el.querySelector('[data-testid="notices"]')?.textContent).toContain('Recuerda fichar');
  });

  it('muestra mensajes vacios cuando no hay nada', async () => {
    const el = await render({ upcomingEvents: [], notices: [] });
    expect(el.textContent).toContain('No hay eventos próximos.');
    expect(el.textContent).toContain('No hay avisos.');
  });
});
