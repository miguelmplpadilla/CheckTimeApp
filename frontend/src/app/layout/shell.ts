import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Sidebar } from './sidebar';

/** Estructura de las paginas con la sesion iniciada: panel lateral y contenido. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, Sidebar],
  template: `
    <div class="layout">
      <app-sidebar />
      <main>
        <router-outlet />
      </main>
    </div>
  `,
  styleUrl: './shell.scss',
})
export class Shell {}
