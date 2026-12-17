package com.checktime.leave;

import com.checktime.team.Employee;
import com.checktime.team.EmployeeRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Vacaciones de ejemplo para los compañeros de ejemplo que aun no tienen ninguna.
 * Se desactiva con {@code checktime.demo-data=false}.
 */
@Configuration
@ConditionalOnProperty(name = "checktime.demo-data", havingValue = "true")
class LeaveStartup {

    /** Se ejecuta despues de crear los compañeros de ejemplo. */
    @Bean
    @Order(10)
    ApplicationRunner seedDemoLeaves(LeaveService service, LeaveRequestRepository repository,
                                     EmployeeRepository employees, Clock clock) {
        return args -> {
            int year = LocalDate.now(clock).getYear();
            List<Employee> colleagues = employees.findAll().stream()
                    .filter(e -> e.getId().startsWith("demo-"))
                    .sorted(java.util.Comparator.comparing(Employee::getFirstName))
                    .toList();
            // {mes, dia inicio, dia fin, aprobada}
            int[][] plans = {
                    {8, 3, 14, 1}, {8, 10, 21, 0}, {7, 20, 31, 1}, {12, 21, 31, 0}, {4, 6, 10, 1}, {10, 13, 16, 0},
            };
            for (int i = 0; i < colleagues.size() && i < plans.length; i++) {
                Employee e = colleagues.get(i);
                if (repository.existsByEmployee(e.getId())) continue;
                int[] p = plans[i];
                LocalDate start = LocalDate.of(year, p[0], p[1]);
                LocalDate end = LocalDate.of(year, p[0], p[2]);
                int days;
                try {
                    days = service.count(start, end).workingDays();
                } catch (RuntimeException ex) {
                    days = 0; // sin conexion con la fuente de festivos: no pasa nada, es un ejemplo
                }
                LeaveRequest r = new LeaveRequest(e.getId(), LeaveType.VACATION, start, end, days, clock.instant(), null, null);
                if (p[3] == 1) r.approve();
                repository.save(r);
            }
        };
    }
}
