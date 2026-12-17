import { Routes } from '@angular/router';
import { FichajePage } from './pages/fichaje-page';
import { CalendarPage } from './calendar/calendar-page';
import { VacationsPage } from './vacations/vacations-page';
import { TeamPage } from './team/team-page';
import { LoginPage } from './auth/login-page';
import { Shell } from './layout/shell';
import { authGuard, guestGuard } from './auth/auth.guards';

export const routes: Routes = [
  { path: 'login', component: LoginPage, canActivate: [guestGuard], title: 'Iniciar sesión · CheckTime' },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'fichaje' },
      { path: 'fichaje', component: FichajePage, title: 'Fichaje · CheckTime' },
      { path: 'calendario', component: CalendarPage, title: 'Calendario · CheckTime' },
      { path: 'vacaciones', component: VacationsPage, title: 'Vacaciones · CheckTime' },
      { path: 'equipo', component: TeamPage, title: 'Equipo · CheckTime' },
    ],
  },
  { path: '**', redirectTo: '' },
];
