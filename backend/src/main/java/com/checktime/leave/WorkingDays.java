package com.checktime.leave;

/**
 * Recuento de un periodo.
 *
 * @param calendarDays dias naturales del periodo
 * @param workingDays  dias laborables (los que se piden)
 * @param weekendDays  sabados y domingos excluidos
 * @param holidayDays  festivos entre semana excluidos
 */
public record WorkingDays(int calendarDays, int workingDays, int weekendDays, int holidayDays) {
}
