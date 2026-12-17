import { Injectable, signal } from '@angular/core';
import { FirebaseError, initializeApp } from 'firebase/app';
import {
  Auth,
  connectAuthEmulator,
  getAuth,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signOut,
} from 'firebase/auth';
import { environment } from '../../environments/environment';

export interface AuthUser {
  uid: string;
  email: string;
}

/**
 * Inicio de sesion con Firebase Authentication, solo con correo y contraseña.
 * No hay registro: las cuentas las crea la empresa desde la consola de Firebase.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly auth: Auth;

  /** undefined mientras Firebase comprueba si ya habia una sesion iniciada. */
  readonly user = signal<AuthUser | null | undefined>(undefined);

  private readonly ready: Promise<AuthUser | null>;

  constructor() {
    this.auth = getAuth(initializeApp(environment.firebase));
    if (environment.authEmulatorUrl) {
      connectAuthEmulator(this.auth, environment.authEmulatorUrl, { disableWarnings: true });
    }
    this.ready = new Promise((resolve) => {
      onAuthStateChanged(this.auth, (u) => {
        const user = u ? { uid: u.uid, email: u.email ?? '' } : null;
        this.user.set(user);
        resolve(user);
      });
    });
  }

  /** Espera a saber si hay una sesion iniciada. */
  whenReady(): Promise<AuthUser | null> {
    return this.ready;
  }

  async login(email: string, password: string): Promise<void> {
    try {
      await signInWithEmailAndPassword(this.auth, email.trim(), password);
    } catch (e) {
      throw new Error(loginErrorMessage(e));
    }
  }

  logout(): Promise<void> {
    return signOut(this.auth);
  }

  /** Token para el backend; Firebase lo renueva solo cuando va a caducar. */
  async idToken(): Promise<string | null> {
    await this.ready;
    return this.auth.currentUser ? this.auth.currentUser.getIdToken() : null;
  }
}

export function loginErrorMessage(e: unknown): string {
  const code = e instanceof FirebaseError ? e.code : '';
  switch (code) {
    case 'auth/invalid-credential':
    case 'auth/invalid-login-credentials':
    case 'auth/wrong-password':
    case 'auth/user-not-found':
      return 'El correo o la contraseña no son correctos';
    case 'auth/invalid-email':
      return 'El correo electrónico no es válido';
    case 'auth/missing-password':
      return 'Escribe la contraseña';
    case 'auth/user-disabled':
      return 'Tu cuenta está desactivada. Habla con tu responsable.';
    case 'auth/too-many-requests':
      return 'Demasiados intentos. Espera unos minutos y vuelve a probar.';
    case 'auth/network-request-failed':
      return 'No hay conexión con el servicio de inicio de sesión';
    default:
      return 'No se ha podido iniciar sesión';
  }
}
