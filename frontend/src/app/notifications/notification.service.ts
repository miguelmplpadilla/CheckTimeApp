import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export type NotificationType = 'EVENT' | 'NOTICE';

export interface NotificationItem {
  id: string;
  type: NotificationType;
  title: string;
  message: string | null;
  /** Fecha/hora ISO-8601: cuando ocurre el evento o cuando se publico el aviso. */
  date: string;
}

export interface NotificationsView {
  upcomingEvents: NotificationItem[];
  notices: NotificationItem[];
}

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);

  current(): Observable<NotificationsView> {
    return this.http.get<NotificationsView>('/api/notifications');
  }
}
