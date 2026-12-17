import { Component, inject, input, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Inicio de sesion con correo y contraseña. No hay registro: las cuentas las da la empresa. */
@Component({
  selector: 'app-login-page',
  templateUrl: './login-page.html',
  styleUrl: './login-page.scss',
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Pagina a la que volver tras iniciar sesion (?volver=/calendario). */
  readonly volver = input<string | undefined>();

  protected readonly email = signal('');
  protected readonly password = signal('');
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);

  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    if (this.submitting()) return;
    if (!this.email().trim() || !this.password()) {
      this.error.set('Escribe tu correo y tu contraseña');
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    try {
      await this.auth.login(this.email(), this.password());
      await this.router.navigateByUrl(this.safeReturnUrl());
    } catch (e) {
      this.error.set(e instanceof Error ? e.message : 'No se ha podido iniciar sesión');
      this.password.set('');
    } finally {
      this.submitting.set(false);
    }
  }

  /** Solo rutas de la propia app, para que ?volver= no pueda llevar a otra web. */
  private safeReturnUrl(): string {
    const url = this.volver();
    return url && url.startsWith('/') && !url.startsWith('//') && !url.startsWith('/login') ? url : '/';
  }
}
