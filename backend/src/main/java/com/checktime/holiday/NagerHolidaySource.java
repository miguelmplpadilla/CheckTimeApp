package com.checktime.holiday;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Festivos de Espana desde la API publica Nager.Date (https://date.nager.at).
 * Se cachean por año en memoria.
 */
@Component
public class NagerHolidaySource implements PublicHolidaySource {

    /** Algunos nombres llegan en ingles. */
    private static final Map<String, String> NAME_FIXES = Map.of(
            "Feast of Saint Stephen", "Sant Esteve");

    private final RestClient client;
    private final Map<Integer, List<PublicHoliday>> cache = new ConcurrentHashMap<>();

    public NagerHolidaySource(@Value("${checktime.holidays.nager-url:https://date.nager.at}") String baseUrl) {
        this.client = RestClient.create(baseUrl);
    }

    @Override
    public List<PublicHoliday> holidays(int year) {
        return cache.computeIfAbsent(year, this::fetch);
    }

    private List<PublicHoliday> fetch(int year) {
        try {
            List<NagerHoliday> body = client.get()
                    .uri("/api/v3/PublicHolidays/{year}/ES", year)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return body == null ? List.of() : body.stream()
                    .map(h -> new PublicHoliday(
                            LocalDate.parse(h.date()),
                            NAME_FIXES.getOrDefault(h.localName(), h.localName()),
                            h.counties() == null ? List.of() : List.copyOf(h.counties())))
                    .toList();
        } catch (RestClientException e) {
            throw new HolidaySourceException("No se han podido obtener los festivos de " + year, e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record NagerHoliday(String date, String localName, List<String> counties) {
    }
}
