package com.checktime.company;

import com.checktime.holiday.Municipality;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/company/location")
public class CompanyController {

    private final CompanyService service;

    public CompanyController(CompanyService service) {
        this.service = service;
    }

    /** Municipio de la empresa (Valencia por defecto); 204 si no hay ninguno valido. */
    @GetMapping
    public ResponseEntity<Municipality> location() {
        return service.location()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    public record LocationRequest(@NotBlank String municipalityCode) {
    }

    @PutMapping
    public Municipality setLocation(@Valid @RequestBody LocationRequest body) {
        return service.setLocation(body.municipalityCode());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badRequest(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
}
