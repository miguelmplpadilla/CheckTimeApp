import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

export interface Municipality {
  /** Codigo INE de 5 digitos. */
  code: string;
  name: string;
  province: string;
  community: string;
  /** Codigo ISO de la comunidad autonoma, p. ej. ES-MD. */
  regionCode: string;
}

export type HolidayScope = 'NATIONAL' | 'REGIONAL' | 'LOCAL';

export interface Holiday {
  /** YYYY-MM-DD */
  date: string;
  name: string;
  scope: HolidayScope;
  /** Solo en festivos locales. */
  id: string | null;
}

@Injectable({ providedIn: 'root' })
export class HolidayService {
  private readonly http = inject(HttpClient);

  searchMunicipalities(query: string): Observable<Municipality[]> {
    return this.http.get<Municipality[]>('/api/municipalities', { params: { q: query } });
  }

  holidays(year: number, municipalityCode?: string | null): Observable<Holiday[]> {
    let params = new HttpParams().set('year', year);
    if (municipalityCode) params = params.set('municipality', municipalityCode);
    return this.http.get<Holiday[]>('/api/holidays', { params });
  }

  /** Municipio de la empresa, o null si aun no se ha elegido. */
  companyLocation(): Observable<Municipality | null> {
    return this.http
      .get<Municipality | null>('/api/company/location', { observe: 'response' })
      .pipe(map((res) => (res.status === 204 ? null : res.body)));
  }

  setCompanyLocation(municipalityCode: string): Observable<Municipality> {
    return this.http.put<Municipality>('/api/company/location', { municipalityCode });
  }

  addLocalHoliday(municipalityCode: string, date: string, name: string): Observable<Holiday> {
    return this.http.post<Holiday>('/api/holidays/local', { municipalityCode, date, name });
  }

  deleteLocalHoliday(id: string): Observable<void> {
    return this.http.delete<void>(`/api/holidays/local/${encodeURIComponent(id)}`);
  }
}
