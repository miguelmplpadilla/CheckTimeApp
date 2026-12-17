package com.checktime.leave;

import java.time.Instant;
import java.time.LocalDate;

/** Solicitud de dias libres. */
public class LeaveRequest {

    /** Null hasta que se guarda. */
    private String id;
    /** Quien pide los dias. */
    private final String employeeId;
    private final LeaveType type;
    private final LocalDate startDate;
    private final LocalDate endDate;
    /** Dias laborables del periodo (sin fines de semana ni festivos), calculados al solicitarlo. */
    private final int workingDays;
    private LeaveStatus status;
    private final Instant createdAt;
    /** Mensaje opcional del empleado para quien aprueba. */
    private final String message;
    /** Quien tiene que aprobarla (se guarda el nombre que habia al pedirla). */
    private final String approverName;

    public LeaveRequest(String employeeId, LeaveType type, LocalDate startDate, LocalDate endDate, int workingDays,
                        Instant createdAt, String message, String approverName) {
        this(null, employeeId, type, startDate, endDate, workingDays, LeaveStatus.PENDING, createdAt, message, approverName);
    }

    LeaveRequest(String id, String employeeId, LeaveType type, LocalDate startDate, LocalDate endDate, int workingDays,
                 LeaveStatus status, Instant createdAt, String message, String approverName) {
        this.id = id;
        this.employeeId = employeeId;
        this.type = type;
        this.startDate = startDate;
        this.endDate = endDate;
        this.workingDays = workingDays;
        this.status = status;
        this.createdAt = createdAt;
        this.message = message;
        this.approverName = approverName;
    }

    void assignId(String id) {
        this.id = id;
    }

    public void approve() {
        this.status = LeaveStatus.APPROVED;
    }

    public void reject() {
        this.status = LeaveStatus.REJECTED;
    }

    /** Si el periodo toca el intervalo [from, to] (ambos incluidos). */
    boolean touches(LocalDate from, LocalDate to) {
        return !startDate.isAfter(to) && !endDate.isBefore(from);
    }

    public String getId() { return id; }
    public String getEmployeeId() { return employeeId; }
    public LeaveType getType() { return type; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getWorkingDays() { return workingDays; }
    public LeaveStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getMessage() { return message; }
    public String getApproverName() { return approverName; }
}
