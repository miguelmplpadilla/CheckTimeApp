import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export type LeaveType = 'VACATION' | 'PERSONAL' | 'MOVING' | 'SICK';
export type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export const LEAVE_TYPES: { value: LeaveType; label: string }[] = [
  { value: 'VACATION', label: 'Vacaciones' },
  { value: 'PERSONAL', label: 'Días personales' },
  { value: 'MOVING', label: 'Mudanza' },
  { value: 'SICK', label: 'Enfermedad' },
];

export const LEAVE_TYPE_LABELS = Object.fromEntries(LEAVE_TYPES.map((t) => [t.value, t.label])) as Record<LeaveType, string>;

export const LEAVE_STATUS_LABELS: Record<LeaveStatus, string> = {
  PENDING: 'Pendiente',
  APPROVED: 'Aprobada',
  REJECTED: 'Rechazada',
};

export interface LeaveRequest {
  id: number;
  type: LeaveType;
  /** YYYY-MM-DD */
  startDate: string;
  endDate: string;
  workingDays: number;
  status: LeaveStatus;
  createdAt: string;
  /** Mensaje opcional para quien aprueba. */
  message: string | null;
  /** Quien tiene que aprobarla. */
  approverName: string | null;
}

/** Dias libres de alguien del equipo (para el calendario). */
export interface TeamLeave {
  id: number;
  type: LeaveType;
  startDate: string;
  endDate: string;
  status: LeaveStatus;
  employeeId: number;
  employeeName: string;
  /** Si es del usuario actual. */
  mine: boolean;
}

export interface Approver {
  name: string;
}

export interface WorkingDays {
  calendarDays: number;
  workingDays: number;
  weekendDays: number;
  holidayDays: number;
}

@Injectable({ providedIn: 'root' })
export class LeaveService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/leave-requests';

  list(year: number): Observable<LeaveRequest[]> {
    return this.http.get<LeaveRequest[]>(this.baseUrl, { params: { year } });
  }

  /** Vacaciones (pendientes o aprobadas) de todo el equipo, incluidas las mias. */
  teamLeaves(year: number): Observable<TeamLeave[]> {
    return this.http.get<TeamLeave[]>(`${this.baseUrl}/team`, { params: { year } });
  }

  workingDays(start: string, end: string): Observable<WorkingDays> {
    return this.http.get<WorkingDays>(`${this.baseUrl}/working-days`, { params: { start, end } });
  }

  approver(): Observable<Approver> {
    return this.http.get<Approver>(`${this.baseUrl}/approver`);
  }

  create(type: LeaveType, startDate: string, endDate: string, message: string | null): Observable<LeaveRequest> {
    return this.http.post<LeaveRequest>(this.baseUrl, { type, startDate, endDate, message });
  }
}
