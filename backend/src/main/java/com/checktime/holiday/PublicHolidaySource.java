package com.checktime.holiday;

import java.util.List;

/** Fuente de festivos nacionales y autonomicos de Espana. */
public interface PublicHolidaySource {

    /** @throws HolidaySourceException si no se puede consultar */
    List<PublicHoliday> holidays(int year);
}
