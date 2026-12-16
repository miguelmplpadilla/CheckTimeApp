import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NotificationService, NotificationsView } from './notification.service';

/** Panel de notificaciones: proximos eventos y avisos. */
@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  templateUrl: './notifications.html',
  styleUrl: './notifications.scss',
})
export class Notifications implements OnInit {
  private readonly service = inject(NotificationService);

  protected readonly view = signal<NotificationsView | null>(null);
  protected readonly error = signal(false);

  ngOnInit(): void {
    this.service.current().subscribe({
      next: (view) => this.view.set(view),
      error: () => this.error.set(true),
    });
  }
}
