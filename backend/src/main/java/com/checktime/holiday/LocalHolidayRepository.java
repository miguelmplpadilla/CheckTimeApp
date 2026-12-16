package com.checktime.holiday;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LocalHolidayRepository extends JpaRepository<LocalHoliday, Long> {

    List<LocalHoliday> findByMunicipalityCodeAndDateBetweenOrderByDateAsc(String municipalityCode, LocalDate from, LocalDate to);

    boolean existsByMunicipalityCodeAndDate(String municipalityCode, LocalDate date);
}
