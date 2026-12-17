package com.checktime.holiday;

import java.time.LocalDate;

/**
 * Festivo local de un municipio (cada ayuntamiento fija los suyos). Solo puede haber uno por municipio y dia,
 * asi que el id es {@code <municipio>_<fecha>}.
 */
public record LocalHoliday(String municipalityCode, LocalDate date, String name) {

    public String id() {
        return municipalityCode + "_" + date;
    }
}
