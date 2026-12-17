import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { authInterceptor } from './auth.interceptor';
import { FakeAuthService, provideFakeAuth } from './auth.testing';
import { loginErrorMessage } from './auth.service';
import { FirebaseError } from 'firebase/app';

describe('authInterceptor', () => {
  let auth: FakeAuthService;
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    const { fake, provider } = provideFakeAuth();
    auth = fake;
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
        provider,
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  /** El token se pide de forma asincrona antes de enviar la peticion. */
  const tick = () => new Promise((r) => setTimeout(r));

  it('envia el token de Firebase al backend', async () => {
    const response = firstValueFrom(http.get('/api/clock'));
    await tick();
    const req = backend.expectOne('/api/clock');
    expect(req.request.headers.get('Authorization')).toBe('Bearer token-de-prueba');
    req.flush({});
    await response;
  });

  it('no envia el token a otras webs', async () => {
    const response = firstValueFrom(http.get('https://date.nager.at/api'));
    await tick();
    const req = backend.expectOne('https://date.nager.at/api');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
    await response;
  });

  it('si el backend dice 401 cierra la sesion y vuelve al login', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const response = firstValueFrom(http.get('/api/clock'));
    await tick();
    backend.expectOne('/api/clock').flush({ detail: 'caducada' }, { status: 401, statusText: 'Unauthorized' });
    await expect(response).rejects.toBeTruthy();
    await tick();
    expect(auth.logout).toHaveBeenCalled();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});

describe('loginErrorMessage', () => {
  it('traduce los errores de Firebase', () => {
    expect(loginErrorMessage(new FirebaseError('auth/invalid-credential', ''))).toBe(
      'El correo o la contraseña no son correctos',
    );
    expect(loginErrorMessage(new FirebaseError('auth/too-many-requests', ''))).toContain('Demasiados intentos');
    expect(loginErrorMessage(new Error('otra cosa'))).toBe('No se ha podido iniciar sesión');
  });
});
