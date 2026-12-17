import { Provider, signal } from '@angular/core';
import { AuthService, AuthUser } from './auth.service';

/** AuthService sin Firebase para los tests. */
export class FakeAuthService {
  readonly user = signal<AuthUser | null | undefined>(null);
  readonly login = vi.fn(async (email: string, _password: string) => {
    this.user.set({ uid: 'uid-1', email });
  });
  readonly logout = vi.fn(async () => {
    this.user.set(null);
  });
  token: string | null = 'token-de-prueba';

  constructor(user: AuthUser | null) {
    this.user.set(user);
  }

  whenReady(): Promise<AuthUser | null> {
    return Promise.resolve(this.user() ?? null);
  }

  idToken(): Promise<string | null> {
    return Promise.resolve(this.user() ? this.token : null);
  }
}

export const TEST_USER: AuthUser = { uid: 'uid-1', email: 'miguel@empresa.test' };

export function provideFakeAuth(user: AuthUser | null = TEST_USER): { fake: FakeAuthService; provider: Provider } {
  const fake = new FakeAuthService(user);
  return { fake, provider: { provide: AuthService, useValue: fake } };
}
