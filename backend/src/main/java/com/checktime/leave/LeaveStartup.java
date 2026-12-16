package com.checktime.leave;

import com.checktime.team.Employee;
import com.checktime.team.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Configuration
class LeaveStartup {

    private static final Logger log = LoggerFactory.getLogger(LeaveStartup.class);

    /** Se ejecuta despues de crear los compañeros de ejemplo. */
    @Bean
    @Order(10)
    ApplicationRunner leaveDataSetup(LeaveService service, LeaveRequestRepository repository,
                                     EmployeeRepository employees, TransactionTemplate tx, Clock clock,
                                     @Value("${checktime.demo-data:false}") boolean demoData) {
        return args -> tx.executeWithoutResult(status -> {
            int assigned = service.assignOrphanRequestsToCurrentUser();
            if (assigned > 0) log.info("{} solicitudes antiguas asignadas al usuario actual", assigned);
            if (demoData) seedDemoLeaves(service, repository, employees, clock);
        });
    }

    /** Vacaciones de ejemplo para los compañeros que aun no tienen ninguna. */
    private static void seedDemoLeaves(LeaveService service, LeaveRequestRepository repository,
                                       EmployeeRepository employees, Clock clock) {
        int year = LocalDate.now(clock).getYear();
        List<Employee> colleagues = employees.findByCurrentUserFalseOrderByFirstNameAscLastNameAsc();
        // {mes, dia inicio, dia fin, aprobada}
        int[][] plans = {
                {8, 3, 14, 1}, {8, 10, 21, 0}, {7, 20, 31, 1}, {12, 21, 31, 0}, {4, 6, 10, 1}, {10, 13, 16, 0},
        };
        for (int i = 0; i < colleagues.size() && i < plans.length; i++) {
            Employee e = colleagues.get(i);
            if (repository.existsByEmployee(e)) continue;
            int[] p = plans[i];
            LocalDate start = LocalDate.of(year, p[0], p[1]);
            LocalDate end = LocalDate.of(year, p[0], p[2]);
            int days;
            try {
                days = service.count(start, end).workingDays();
            } catch (RuntimeException ex) {
                days = 0; // sin conexion con la fuente de festivos: no pasa nada, es un ejemplo
            }
            LeaveRequest r = new LeaveRequest(e, LeaveType.VACATION, start, end, days, clock.instant(), null, null);
            if (p[3] == 1) r.approve();
            repository.save(r);
        }
    }
}
