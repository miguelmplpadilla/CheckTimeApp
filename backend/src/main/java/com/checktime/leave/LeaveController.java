package com.checktime.leave;

import com.checktime.holiday.HolidaySourceException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/leave-requests")
public class LeaveController {

    private final LeaveService service;

    public LeaveController(LeaveService service) {
        this.service = service;
    }

    @GetMapping
    public List<LeaveRequestView> list(@RequestParam("year") int year) {
        return service.forYear(year);
    }

    /** Vacaciones y dias libres de todo el equipo (para el calendario). */
    @GetMapping("/team")
    public List<TeamLeaveView> team(@RequestParam("year") int year) {
        return service.teamForYear(year);
    }

    /** Calcula los dias laborables de un periodo sin crear la solicitud. */
    @GetMapping("/working-days")
    public WorkingDays workingDays(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return service.count(start, end);
    }

    @GetMapping("/approver")
    public Approver approver() {
        return service.approver();
    }

    public record NewLeaveRequest(@NotNull LeaveType type, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
                                  @Size(max = 500) String message) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveRequestView create(@Valid @RequestBody NewLeaveRequest body) {
        return service.request(body.type(), body.startDate(), body.endDate(), body.message());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badRequest(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(HolidaySourceException.class)
    public ProblemDetail sourceUnavailable(HolidaySourceException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "No se pueden calcular los días: " + ex.getMessage());
    }
}
