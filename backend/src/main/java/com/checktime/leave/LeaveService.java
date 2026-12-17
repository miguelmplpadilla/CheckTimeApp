package com.checktime.leave;

import com.checktime.company.CompanyService;
import com.checktime.holiday.Holiday;
import com.checktime.holiday.HolidayService;
import com.checktime.holiday.Municipality;
import com.checktime.team.Employee;
import com.checktime.team.EmployeeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class LeaveService {

    /** Limite para evitar peticiones absurdas. */
    static final int MAX_CALENDAR_DAYS = 366;
    static final int MAX_MESSAGE_LENGTH = 500;

    private final LeaveRequestRepository repository;
    private final HolidayService holidays;
    private final CompanyService company;
    private final EmployeeService employees;
    private final Clock clock;
    private final String approverName;

    public LeaveService(LeaveRequestRepository repository, HolidayService holidays, CompanyService company,
                        EmployeeService employees, Clock clock,
                        @Value("${checktime.leave.approver-name:tu responsable}") String approverName) {
        this.repository = repository;
        this.holidays = holidays;
        this.company = company;
        this.employees = employees;
        this.clock = clock;
        this.approverName = approverName;
    }

    /** Quien aprueba las solicitudes. Cuando haya equipos, sera el responsable de cada empleado. */
    public Approver approver() {
        return new Approver(approverName);
    }

    /** Cuenta los dias laborables entre dos fechas (ambas incluidas) segun los festivos de la empresa. */
    public WorkingDays count(LocalDate start, LocalDate end) {
        validateRange(start, end);
        Set<LocalDate> holidayDates = holidayDates(start.getYear(), end.getYear());
        int weekend = 0, holiday = 0, working = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) weekend++;
            else if (holidayDates.contains(d)) holiday++;
            else working++;
        }
        return new WorkingDays((int) ChronoUnit.DAYS.between(start, end) + 1, working, weekend, holiday);
    }

    /** Crea la solicitud en estado pendiente, con un mensaje opcional para quien la aprueba. */
    public LeaveRequestView request(LeaveType type, LocalDate start, LocalDate end, String message) {
        String cleanMessage = message == null || message.isBlank() ? null : message.strip();
        if (cleanMessage != null && cleanMessage.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("El mensaje no puede superar " + MAX_MESSAGE_LENGTH + " caracteres");
        }
        WorkingDays days = count(start, end);
        if (days.workingDays() == 0) {
            throw new IllegalArgumentException("El periodo no incluye ningún día laborable");
        }
        Employee me = employees.currentEmployee();
        if (!repository.findOverlapping(me.getId(), start, end).isEmpty()) {
            throw new IllegalArgumentException("Ya tienes una solicitud que coincide con esas fechas");
        }
        LeaveRequest saved = repository.save(
                new LeaveRequest(me.getId(), type, start, end, days.workingDays(), clock.instant(), cleanMessage, approverName));
        return LeaveRequestView.of(saved);
    }

    /** Mis solicitudes del año. */
    public List<LeaveRequestView> forYear(int year) {
        return repository.findTouching(employees.currentEmployee().getId(), LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
                .stream().map(LeaveRequestView::of).toList();
    }

    /** Dias libres (pendientes o aprobados) de todo el equipo, incluido yo, que tocan el año. */
    public List<TeamLeaveView> teamForYear(int year) {
        String myId = employees.currentEmployee().getId();
        Map<String, Employee> team = employees.allById();
        record Row(LeaveRequest request, String name) {}
        return repository.findTeamTouching(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)).stream()
                .map(r -> {
                    Employee e = team.get(r.getEmployeeId());
                    return new Row(r, e == null ? "" : e.fullName());
                })
                .sorted(Comparator.comparing((Row row) -> row.request().getStartDate())
                        .thenComparing(Row::name, String.CASE_INSENSITIVE_ORDER))
                .map(row -> {
                    LeaveRequest r = row.request();
                    return new TeamLeaveView(r.getId(), r.getType(), r.getStartDate(), r.getEndDate(), r.getStatus(),
                            r.getEmployeeId(), row.name(), r.getEmployeeId().equals(myId));
                })
                .toList();
    }

    private Set<LocalDate> holidayDates(int fromYear, int toYear) {
        String municipality = company.location().map(Municipality::code).orElse(null);
        Set<LocalDate> dates = new HashSet<>();
        for (int y = fromYear; y <= toYear; y++) {
            holidays.holidays(y, municipality).stream().map(Holiday::date).forEach(dates::add);
        }
        return dates;
    }

    private static void validateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) throw new IllegalArgumentException("Indica la fecha de inicio y de fin");
        if (end.isBefore(start)) throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio");
        if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_CALENDAR_DAYS) {
            throw new IllegalArgumentException("El periodo no puede superar un año");
        }
    }
}
