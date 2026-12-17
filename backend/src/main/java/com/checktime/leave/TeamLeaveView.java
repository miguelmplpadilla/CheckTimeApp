package com.checktime.leave;

import java.time.LocalDate;

/**
 * Dias libres de alguien del equipo (para el calendario).
 *
 * @param mine si es del usuario actual
 */
public record TeamLeaveView(String id, LeaveType type, LocalDate startDate, LocalDate endDate, LeaveStatus status,
                            String employeeId, String employeeName, boolean mine) {
}
