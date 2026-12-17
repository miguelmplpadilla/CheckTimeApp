package com.checktime.holiday;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class HolidayService {

    private final PublicHolidaySource publicHolidays;
    private final LocalHolidayRepository localHolidays;
    private final MunicipalityCatalog municipalities;

    public HolidayService(PublicHolidaySource publicHolidays, LocalHolidayRepository localHolidays,
                          MunicipalityCatalog municipalities) {
        this.publicHolidays = publicHolidays;
        this.localHolidays = localHolidays;
        this.municipalities = municipalities;
    }

    /**
     * Festivos del año: nacionales siempre; autonomicos y locales si se indica municipio.
     */
    public List<Holiday> holidays(int year, String municipalityCode) {
        Municipality municipality = municipalityCode == null ? null : requireMunicipality(municipalityCode);
        List<Holiday> result = new ArrayList<>();
        for (PublicHoliday h : publicHolidays.holidays(year)) {
            if (h.isNational()) {
                result.add(new Holiday(h.date(), h.name(), HolidayScope.NATIONAL, null));
            } else if (municipality != null && h.regionCodes().contains(municipality.regionCode())) {
                result.add(new Holiday(h.date(), h.name(), HolidayScope.REGIONAL, null));
            }
        }
        if (municipality != null) {
            localHolidays.findByMunicipality(municipality.code(), LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
                    .forEach(l -> result.add(new Holiday(l.date(), l.name(), HolidayScope.LOCAL, l.id())));
        }
        result.sort(Comparator.comparing(Holiday::date).thenComparing(Holiday::scope));
        return result;
    }

    public Holiday addLocal(String municipalityCode, LocalDate date, String name) {
        requireMunicipality(municipalityCode);
        LocalHoliday holiday = new LocalHoliday(municipalityCode, date, name.trim());
        if (!localHolidays.createIfAbsent(holiday)) {
            throw new IllegalArgumentException("Ya hay un festivo local ese día");
        }
        return new Holiday(holiday.date(), holiday.name(), HolidayScope.LOCAL, holiday.id());
    }

    public void deleteLocal(String id) {
        localHolidays.deleteById(id);
    }

    private Municipality requireMunicipality(String code) {
        return municipalities.find(code)
                .orElseThrow(() -> new IllegalArgumentException("Municipio desconocido: " + code));
    }
}
