package com.checktime.leave;

import java.time.LocalDate;

/**
 * Dias libres de alguien del equipo (para el calendario).
 *
 * @param mine si es del usuario actual
 */
public record TeamLeaveView(Long id, LeaveType type, LocalDate startDate, LocalDate endDate, LeaveStatus status,
                            Long employeeId, String employeeName, boolean mine) {
}
