import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { FakeAuthService, TEST_USER, provideFakeAuth } from './auth/auth.testing';

describe('App', () => {
  let auth: FakeAuthService;

  function setUp(signedIn: boolean) {
    const { fake, provider } = provideFakeAuth(signedIn ? TEST_USER : null);
    auth = fake;
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter(routes, withComponentInputBinding()),
        provider,
      ],
    });
  }

  describe('con la sesion iniciada', () => {
    beforeEach(() => setUp(true));

    it('muestra el panel lateral con las cuatro opciones y el usuario', async () => {
      const harness = await RouterTestingHarness.create('/');
      const el = harness.fixture.nativeElement as HTMLElement;
      const links = Array.from(el.querySelectorAll('app-sidebar a'));
      expect(links.map((a) => a.textContent?.trim())).toEqual(['Fichaje', 'Calendario', 'Vacaciones', 'Equipo']);
      expect(el.querySelector('[data-testid="user-email"]')!.textContent).toContain('miguel@empresa.test');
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

    it('el login lleva al fichaje si ya hay sesion', async () => {
      await RouterTestingHarness.create('/login');
      expect(TestBed.inject(Router).url).toBe('/fichaje');
    });

    it('cerrar sesion vuelve al login', async () => {
      const harness = await RouterTestingHarness.create('/');
      (harness.fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('[data-testid="logout"]')!.click();
      await harness.fixture.whenStable();
      expect(auth.logout).toHaveBeenCalled();
      expect(TestBed.inject(Router).url).toBe('/login');
    });
  });

  describe('sin sesion', () => {
    beforeEach(() => setUp(false));

    it('lleva al login y no muestra el panel lateral', async () => {
      const harness = await RouterTestingHarness.create('/');
      expect(TestBed.inject(Router).url).toBe('/login?volver=%2Ffichaje');
      const el = harness.fixture.nativeElement as HTMLElement;
      expect(el.querySelector('[data-testid="login-form"]')).not.toBeNull();
      expect(el.querySelector('app-sidebar')).toBeNull();
    });

    it('recuerda la pagina a la que iba', async () => {
      await RouterTestingHarness.create('/calendario');
      expect(TestBed.inject(Router).url).toBe('/login?volver=%2Fcalendario');
    });
  });
});
