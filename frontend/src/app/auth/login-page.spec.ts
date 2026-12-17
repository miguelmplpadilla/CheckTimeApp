import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Component } from '@angular/core';
import { LoginPage } from './login-page';
import { FakeAuthService, provideFakeAuth } from './auth.testing';

@Component({ template: 'inicio' })
class Home {}

describe('LoginPage', () => {
  let auth: FakeAuthService;
  let harness: RouterTestingHarness;
  const el = () => harness.fixture.nativeElement as HTMLElement;
  const q = <T extends HTMLElement = HTMLElement>(sel: string) => el().querySelector<T>(sel);

  function type(selector: string, value: string) {
    const input = q<HTMLInputElement>(selector)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
    harness.fixture.detectChanges();
  }

  async function submit() {
    q<HTMLButtonElement>('[data-testid="login-submit"]')!.click();
    await harness.fixture.whenStable();
    harness.fixture.detectChanges();
  }

  beforeEach(async () => {
    const { fake, provider } = provideFakeAuth(null);
    auth = fake;
    TestBed.configureTestingModule({
      providers: [
        provideRouter(
          [
            { path: 'login', component: LoginPage },
            { path: '**', component: Home },
          ],
          withComponentInputBinding(),
        ),
        provider,
      ],
    });
  });

  it('solo pide correo y contraseña: no hay registro', async () => {
    harness = await RouterTestingHarness.create('/login');
    expect(q('input[type="email"]')).not.toBeNull();
    expect(q('input[type="password"]')).not.toBeNull();
    expect(el().textContent).not.toMatch(/regist|crear cuenta/i);
  });

  it('inicia sesion y vuelve a la pagina que se pedia', async () => {
    harness = await RouterTestingHarness.create('/login?volver=%2Fcalendario');
    type('[data-testid="login-email"]', 'ana@empresa.test');
    type('[data-testid="login-password"]', 'secreto');
    await submit();
    expect(auth.login).toHaveBeenCalledWith('ana@empresa.test', 'secreto');
    expect(TestBed.inject(Router).url).toBe('/calendario');
  });

  it('no deja volver a otra web', async () => {
    harness = await RouterTestingHarness.create('/login?volver=%2F%2Fmalo.test');
    type('[data-testid="login-email"]', 'ana@empresa.test');
    type('[data-testid="login-password"]', 'secreto');
    await submit();
    expect(TestBed.inject(Router).url).toBe('/');
  });

  it('muestra el error y vacia la contraseña si falla', async () => {
    auth.login.mockRejectedValueOnce(new Error('El correo o la contraseña no son correctos'));
    harness = await RouterTestingHarness.create('/login');
    type('[data-testid="login-email"]', 'ana@empresa.test');
    type('[data-testid="login-password"]', 'mala');
    await submit();
    expect(q('[role="alert"]')!.textContent).toContain('El correo o la contraseña no son correctos');
    expect(q<HTMLInputElement>('[data-testid="login-password"]')!.value).toBe('');
    expect(TestBed.inject(Router).url).toBe('/login');
  });

  it('pide los dos campos antes de llamar a Firebase', async () => {
    harness = await RouterTestingHarness.create('/login');
    await submit();
    expect(q('[role="alert"]')!.textContent).toContain('Escribe tu correo y tu contraseña');
    expect(auth.login).not.toHaveBeenCalled();
  });
});
