package com.checktime.leave;

import com.checktime.company.CompanyService;
import com.checktime.holiday.*;
import com.checktime.team.Employee;
import com.checktime.team.EmployeeRepository;
import com.checktime.team.EmployeeService;
import com.checktime.support.FirestoreTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.*;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LeaveServiceTest extends FirestoreTest {

    @Autowired LeaveRequestRepository repository;
    @Autowired LocalHolidayRepository localHolidays;
    @Autowired MunicipalityCatalog catalog;
    @Autowired CompanyService company; // Valencia por defecto
    @Autowired EmployeeService employees;
    @Autowired EmployeeRepository employeeRepository;

    LeaveService service;

    @BeforeEach
    void setUp() {
        // 2026: 19/3 (jueves, San José, Comunitat Valenciana), 6/4 (lunes, solo Cataluña...) y 1/1 nacional
        PublicHolidaySource fake = year -> List.of(
                new PublicHoliday(LocalDate.of(year, 1, 1), "Año Nuevo", List.of()),
                new PublicHoliday(LocalDate.of(year, 3, 19), "San José", List.of("ES-VC")),
                new PublicHoliday(LocalDate.of(year, 4, 23), "Sant Jordi", List.of("ES-CT")));
        HolidayService holidays = new HolidayService(fake, localHolidays, catalog);
        Clock clock = Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC);
        service = new LeaveService(repository, holidays, company, employees, clock, "Ana García");
    }

    @Test
    void excludesWeekendsAndCompanyHolidays() {
        // Lunes 16/3 a domingo 22/3: 7 dias naturales, 2 de fin de semana, jueves 19 festivo en Valencia
        WorkingDays days = service.count(LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 22));
        assertThat(days).isEqualTo(new WorkingDays(7, 4, 2, 1));
    }

    @Test
    void holidaysOfOtherRegionsDoNotCount() {
        // Jueves 23/4 es festivo en Cataluña, no en Valencia
        assertThat(service.count(LocalDate.of(2026, 4, 23), LocalDate.of(2026, 4, 23)).workingDays()).isEqualTo(1);
    }

    @Test
    void localHolidaysAreExcludedToo() {
        new HolidayService(year -> List.of(), localHolidays, catalog)
                .addLocal("46250", LocalDate.of(2026, 1, 22), "San Vicente Mártir");
        assertThat(service.count(LocalDate.of(2026, 1, 19), LocalDate.of(2026, 1, 23)).workingDays()).isEqualTo(4);
    }

    @Test
    void rangesAcrossYearsUseBothYearsHolidays() {
        // Lunes 28/12/2026 a domingo 3/1/2027: 1/1/2027 viernes festivo
        WorkingDays days = service.count(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 3));
        assertThat(days).isEqualTo(new WorkingDays(7, 4, 2, 1));
    }

    @Test
    void newRequestsArePendingAndListedByYear() {
        LeaveRequestView r = service.request(LeaveType.VACATION, LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 14), null);
        assertThat(r.status()).isEqualTo(LeaveStatus.PENDING);
        assertThat(r.workingDays()).isEqualTo(10);
        assertThat(service.forYear(2026)).extracting(LeaveRequestView::id).containsExactly(r.id());
        assertThat(service.forYear(2025)).isEmpty();
    }

    @Test
    void rejectsInvalidPeriods() {
        assertThatThrownBy(() -> service.request(LeaveType.PERSONAL, LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 8), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("anterior");
        // Sabado y domingo: no hay dias laborables
        assertThatThrownBy(() -> service.request(LeaveType.PERSONAL, LocalDate.of(2026, 5, 9), LocalDate.of(2026, 5, 10), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("laborable");
        assertThatThrownBy(() -> service.request(LeaveType.VACATION, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 6, 1), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("año");
    }

    @Test
    void storesOptionalMessageAndApprover() {
        LeaveRequestView withMessage = service.request(LeaveType.VACATION,
                LocalDate.of(2026, 7, 6), LocalDate.of(2026, 7, 10), "  Me voy de viaje con la familia  ");
        assertThat(withMessage.message()).isEqualTo("Me voy de viaje con la familia");
        assertThat(withMessage.approverName()).isEqualTo("Ana García");

        LeaveRequestView blank = service.request(LeaveType.PERSONAL,
                LocalDate.of(2026, 7, 13), LocalDate.of(2026, 7, 13), "   ");
        assertThat(blank.message()).isNull();

        assertThatThrownBy(() -> service.request(LeaveType.PERSONAL,
                LocalDate.of(2026, 7, 20), LocalDate.of(2026, 7, 20), "x".repeat(501)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("500");
        assertThat(service.approver().name()).isEqualTo("Ana García");
    }

    @Test
    void teamCalendarShowsEveryonesLeavesButMyListOnlyMine() {
        employees.updateMe("Miguel", "Pérez", "Dev");
        Employee lucia = employeeRepository.save(new Employee("lucia", null, "Lucía", "Ferrer", "Responsable"));
        LeaveRequest hers = new LeaveRequest(lucia.getId(), LeaveType.VACATION,
                LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 14), 10, Instant.now(), null, null);
        hers.approve();
        repository.save(hers);
        LeaveRequest rejected = new LeaveRequest(lucia.getId(), LeaveType.PERSONAL,
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 1), 1, Instant.now(), null, null);
        rejected.reject();
        repository.save(rejected);
        // Mis vacaciones pueden coincidir con las de un compañero
        LeaveRequestView mine = service.request(LeaveType.VACATION, LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 14), null);

        assertThat(service.forYear(2026)).extracting(LeaveRequestView::id).containsExactly(mine.id());
        assertThat(service.teamForYear(2026))
                .extracting(TeamLeaveView::employeeName, TeamLeaveView::status, TeamLeaveView::mine)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Lucía Ferrer", LeaveStatus.APPROVED, false),
                        org.assertj.core.groups.Tuple.tuple("Miguel Pérez", LeaveStatus.PENDING, true));
        assertThat(service.teamForYear(2026)).extracting(TeamLeaveView::id).doesNotContain(rejected.getId());
    }

    @Test
    void requestsSpanningTwoYearsAppearInBoth() {
        LeaveRequestView r = service.request(LeaveType.VACATION, LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 8), null);
        assertThat(service.forYear(2026)).extracting(LeaveRequestView::id).containsExactly(r.id());
        assertThat(service.forYear(2027)).extracting(LeaveRequestView::id).containsExactly(r.id());
        assertThat(service.teamForYear(2027)).extracting(TeamLeaveView::id).containsExactly(r.id());
    }

    @Test
    void otherUsersRequestsDoNotBlockMine() {
        service.request(LeaveType.VACATION, LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 14), null);
        user.signInAs("otro-empleado", "otro@checktime.test");
        assertThat(service.forYear(2026)).isEmpty();
        assertThat(service.request(LeaveType.VACATION, LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 14), null)
                .status()).isEqualTo(LeaveStatus.PENDING);
    }

    @Test
    void rejectsOverlappingRequests() {
        service.request(LeaveType.VACATION, LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 14), null);
        assertThatThrownBy(() -> service.request(LeaveType.MOVING, LocalDate.of(2026, 8, 14), LocalDate.of(2026, 8, 17), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("coincide");
    }
}
