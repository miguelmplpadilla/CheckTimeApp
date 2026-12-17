package com.checktime.holiday;

import java.time.LocalDate;

/**
 * @param id solo para festivos locales (permite borrarlos); null en el resto
 */
public record Holiday(LocalDate date, String name, HolidayScope scope, String id) {
}
