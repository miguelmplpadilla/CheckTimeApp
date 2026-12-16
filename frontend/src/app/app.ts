import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Sidebar } from './layout/sidebar';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Sidebar],
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {}
