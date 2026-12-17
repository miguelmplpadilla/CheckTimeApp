package com.checktime.holiday;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class HolidayController {

    private final HolidayService holidays;
    private final MunicipalityCatalog municipalities;

    public HolidayController(HolidayService holidays, MunicipalityCatalog municipalities) {
        this.holidays = holidays;
        this.municipalities = municipalities;
    }

    @GetMapping("/municipalities")
    public List<Municipality> searchMunicipalities(@RequestParam("q") String query) {
        return municipalities.search(query, 20);
    }

    @GetMapping("/holidays")
    public List<Holiday> holidays(@RequestParam("year") int year,
                                  @RequestParam(value = "municipality", required = false) String municipality) {
        if (year < 1975 || year > 2100) throw new IllegalArgumentException("Año fuera de rango");
        return holidays.holidays(year, municipality);
    }

    public record NewLocalHoliday(
            @NotBlank @Pattern(regexp = "\\d{5}") String municipalityCode,
            @NotNull LocalDate date,
            @NotBlank @Size(max = 255) String name) {
    }

    @PostMapping("/holidays/local")
    @ResponseStatus(HttpStatus.CREATED)
    public Holiday addLocal(@Valid @RequestBody NewLocalHoliday body) {
        return holidays.addLocal(body.municipalityCode(), body.date(), body.name());
    }

    @DeleteMapping("/holidays/local/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLocal(@PathVariable("id") String id) {
        holidays.deleteLocal(id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badRequest(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(HolidaySourceException.class)
    public ProblemDetail sourceUnavailable(HolidaySourceException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }
}
