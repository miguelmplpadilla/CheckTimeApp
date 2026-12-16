package com.checktime.holiday;

import java.time.LocalDate;
import java.util.List;

/**
 * Festivo nacional o autonomico de una fuente externa.
 *
 * @param regionCodes comunidades en las que aplica (ISO 3166-2); vacio si es nacional
 */
public record PublicHoliday(LocalDate date, String name, List<String> regionCodes) {

    public boolean isNational() {
        return regionCodes.isEmpty();
    }
}
