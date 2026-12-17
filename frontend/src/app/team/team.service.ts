import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface Employee {
  id: string;
  firstName: string;
  lastName: string;
  jobTitle: string;
  /** URL de la foto de perfil, o null si no tiene. */
  photoUrl: string | null;
}

export interface ProfileUpdate {
  firstName: string;
  lastName: string;
  jobTitle: string;
}

/** Lo que admite el backend: la foto se guarda en un documento de Firestore (maximo 1 MiB). */
export const MAX_PHOTO_BYTES = 1_000_000;
export const PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];

@Injectable({ providedIn: 'root' })
export class TeamService {
  private readonly http = inject(HttpClient);

  me(): Observable<Employee> {
    return this.http.get<Employee>('/api/team/me');
  }

  updateMe(profile: ProfileUpdate): Observable<Employee> {
    return this.http.put<Employee>('/api/team/me', profile);
  }

  setMyPhoto(file: File): Observable<Employee> {
    const form = new FormData();
    form.append('file', file);
    return this.http.put<Employee>('/api/team/me/photo', form);
  }

  removeMyPhoto(): Observable<Employee> {
    return this.http.delete<Employee>('/api/team/me/photo');
  }

  colleagues(): Observable<Employee[]> {
    return this.http.get<Employee[]>('/api/team/colleagues');
  }
}
