export const MONTHS = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto',
  'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'];

export const WEEKDAYS = ['L', 'M', 'X', 'J', 'V', 'S', 'D'];

/** Fecha local en formato YYYY-MM-DD (mes 0-11). */
export function isoDate(year: number, month: number, day: number): string {
  return `${year}-${String(month + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function todayIso(): string {
  const now = new Date();
  return isoDate(now.getFullYear(), now.getMonth(), now.getDate());
}

/** Convierte YYYY-MM-DD a Date local (sin problemas de zona horaria). */
export function parseIso(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d);
}

export function isWeekend(date: Date): boolean {
  return date.getDay() === 0 || date.getDay() === 6;
}

/** Huecos antes del dia 1 en una semana que empieza en lunes. */
export function mondayOffset(year: number, month: number): number {
  return (new Date(year, month, 1).getDay() + 6) % 7;
}

export function daysInMonth(year: number, month: number): number {
  return new Date(year, month + 1, 0).getDate();
}

/** Suma dias a una fecha YYYY-MM-DD. */
export function addDays(iso: string, days: number): string {
  const d = parseIso(iso);
  d.setDate(d.getDate() + days);
  return isoDate(d.getFullYear(), d.getMonth(), d.getDate());
}

/** Todas las fechas YYYY-MM-DD entre dos fechas, ambas incluidas. */
export function datesBetween(startIso: string, endIso: string): string[] {
  const dates: string[] = [];
  for (let iso = startIso; iso <= endIso; iso = addDays(iso, 1)) dates.push(iso);
  return dates;
}
