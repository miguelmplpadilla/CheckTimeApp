import { Component } from '@angular/core';
import { TimeClock } from '../clock/time-clock';
import { Notifications } from '../notifications/notifications';

/** Pagina de fichaje: reloj a la izquierda y notificaciones a la derecha. */
@Component({
  selector: 'app-fichaje-page',
  imports: [TimeClock, Notifications],
  template: `
    <div class="fichaje">
      <app-time-clock />
      <app-notifications />
    </div>
  `,
  styles: `
    .fichaje {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-start;
      justify-content: center;
      gap: 1.5rem;
    }
  `,
})
export class FichajePage {}
