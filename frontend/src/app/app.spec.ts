import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { App } from './app';
import { routes } from './app.routes';

describe('App', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter(routes, withComponentInputBinding()),
      ],
    });
  });

  it('muestra el panel lateral con las cuatro opciones', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const links = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('app-sidebar a'));
    expect(links.map((a) => a.textContent?.trim())).toEqual(['Fichaje', 'Calendario', 'Vacaciones', 'Equipo']);
  });

  it('por defecto abre el fichaje con el reloj y las notificaciones', async () => {
    const harness = await RouterTestingHarness.create('/');
    expect(harness.routeNativeElement?.querySelector('app-time-clock')).not.toBeNull();
    expect(harness.routeNativeElement?.querySelector('app-notifications')).not.toBeNull();
  });

  it('calendario abre la pagina del calendario', async () => {
    const harness = await RouterTestingHarness.create('/calendario');
    expect(harness.routeNativeElement?.querySelector('.calendar-page')).not.toBeNull();
  });

  it('equipo abre la pagina del equipo', async () => {
    const harness = await RouterTestingHarness.create('/equipo');
    expect(harness.routeNativeElement?.querySelector('.team-page')).not.toBeNull();
  });
});
