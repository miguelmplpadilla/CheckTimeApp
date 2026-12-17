package com.checktime.leave;

import java.time.Instant;
import java.time.LocalDate;

public record LeaveRequestView(String id, LeaveType type, LocalDate startDate, LocalDate endDate,
                               int workingDays, LeaveStatus status, Instant createdAt,
                               String message, String approverName) {

    static LeaveRequestView of(LeaveRequest r) {
        return new LeaveRequestView(r.getId(), r.getType(), r.getStartDate(), r.getEndDate(),
                r.getWorkingDays(), r.getStatus(), r.getCreatedAt(), r.getMessage(), r.getApproverName());
    }
}
