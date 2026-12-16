package com.checktime.leave;

import com.checktime.team.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    /** Solicitudes del empleado que se solapan con el periodo (las rechazadas no cuentan). */
    @Query("""
            select r from LeaveRequest r
            where r.employee = :employee and r.startDate <= :end and r.endDate >= :start
              and r.status <> com.checktime.leave.LeaveStatus.REJECTED
            """)
    List<LeaveRequest> findOverlapping(@Param("employee") Employee employee,
                                       @Param("start") LocalDate start, @Param("end") LocalDate end);

    /** Solicitudes del empleado que tocan el periodo. */
    @Query("""
            select r from LeaveRequest r
            where r.employee = :employee and r.startDate <= :to and r.endDate >= :from
            order by r.startDate desc
            """)
    List<LeaveRequest> findTouching(@Param("employee") Employee employee,
                                    @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** Solicitudes no rechazadas de todo el equipo que tocan el periodo. */
    @Query("""
            select r from LeaveRequest r join fetch r.employee e
            where r.startDate <= :to and r.endDate >= :from
              and r.status <> com.checktime.leave.LeaveStatus.REJECTED
            order by r.startDate asc, e.firstName asc
            """)
    List<LeaveRequest> findTeamTouching(@Param("from") LocalDate from, @Param("to") LocalDate to);

    List<LeaveRequest> findByEmployeeIsNull();

    boolean existsByEmployee(Employee employee);
}
