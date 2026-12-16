package com.checktime.leave;

import com.checktime.team.Employee;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

/** Solicitud de dias libres. */
@Entity
@Table(name = "leave_request")
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Quien pide los dias. Nullable solo por las solicitudes antiguas (se asignan al arrancar). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveType type;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    /** Dias laborables del periodo (sin fines de semana ni festivos), calculados al solicitarlo. */
    @Column(nullable = false)
    private int workingDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveStatus status = LeaveStatus.PENDING;

    @Column(nullable = false)
    private Instant createdAt;

    /** Mensaje opcional del empleado para quien aprueba. */
    @Column(length = 500)
    private String message;

    /** Quien tiene que aprobarla (se guarda el nombre que habia al pedirla). */
    private String approverName;

    protected LeaveRequest() {
    }

    public LeaveRequest(Employee employee, LeaveType type, LocalDate startDate, LocalDate endDate, int workingDays,
                        Instant createdAt, String message, String approverName) {
        this.employee = employee;
        this.type = type;
        this.startDate = startDate;
        this.endDate = endDate;
        this.workingDays = workingDays;
        this.createdAt = createdAt;
        this.message = message;
        this.approverName = approverName;
    }

    public void assignTo(Employee employee) {
        this.employee = employee;
    }

    public void approve() {
        this.status = LeaveStatus.APPROVED;
    }

    public void reject() {
        this.status = LeaveStatus.REJECTED;
    }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public LeaveType getType() { return type; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getWorkingDays() { return workingDays; }
    public LeaveStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getMessage() { return message; }
    public String getApproverName() { return approverName; }
}
