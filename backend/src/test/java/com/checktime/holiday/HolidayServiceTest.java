package com.checktime.holiday;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class HolidayServiceTest {

    @Autowired
    LocalHolidayRepository localRepository;
    @Autowired
    MunicipalityCatalog catalog;

    HolidayService service;

    @BeforeEach
    void setUp() {
        PublicHolidaySource fake = year -> List.of(
                new PublicHoliday(LocalDate.of(year, 1, 1), "Año Nuevo", List.of()),
                new PublicHoliday(LocalDate.of(year, 5, 2), "Fiesta de la Comunidad de Madrid", List.of("ES-MD")),
                new PublicHoliday(LocalDate.of(year, 9, 11), "Diada", List.of("ES-CT")));
        service = new HolidayService(fake, localRepository, catalog);
    }

    @Test
    void withoutMunicipalityOnlyNational() {
        assertThat(service.holidays(2026, null)).extracting(Holiday::name).containsExactly("Año Nuevo");
    }

    @Test
    void includesRegionalAndLocalHolidaysOfTheMunicipality() {
        service.addLocal("28079", LocalDate.of(2026, 5, 15), "San Isidro");
        service.addLocal("28079", LocalDate.of(2027, 5, 15), "San Isidro 2027");
        service.addLocal("08019", LocalDate.of(2026, 9, 24), "La Mercè");

        List<Holiday> madrid = service.holidays(2026, "28079");
        assertThat(madrid).extracting(Holiday::name, Holiday::scope).containsExactly(
                org.assertj.core.groups.Tuple.tuple("Año Nuevo", HolidayScope.NATIONAL),
                org.assertj.core.groups.Tuple.tuple("Fiesta de la Comunidad de Madrid", HolidayScope.REGIONAL),
                org.assertj.core.groups.Tuple.tuple("San Isidro", HolidayScope.LOCAL));
        assertThat(madrid.get(2).id()).isNotNull();
    }

    @Test
    void localHolidaysCanBeDeletedAndAreValidated() {
        Holiday h = service.addLocal("28079", LocalDate.of(2026, 5, 15), "San Isidro");
        assertThatThrownBy(() -> service.addLocal("28079", LocalDate.of(2026, 5, 15), "Otro"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.addLocal("99999", LocalDate.of(2026, 5, 15), "X"))
                .isInstanceOf(IllegalArgumentException.class);

        service.deleteLocal(h.id());
        assertThat(service.holidays(2026, "28079")).extracting(Holiday::scope).doesNotContain(HolidayScope.LOCAL);
    }
}
