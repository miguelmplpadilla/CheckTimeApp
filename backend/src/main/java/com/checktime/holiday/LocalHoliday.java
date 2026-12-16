package com.checktime.holiday;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Festivo local de un municipio (cada ayuntamiento fija los suyos). */
@Entity
@Table(name = "local_holiday", uniqueConstraints = @UniqueConstraint(columnNames = {"municipalityCode", "date"}))
public class LocalHoliday {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 5)
    private String municipalityCode;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String name;

    protected LocalHoliday() {
    }

    public LocalHoliday(String municipalityCode, LocalDate date, String name) {
        this.municipalityCode = municipalityCode;
        this.date = date;
        this.name = name;
    }

    public Long getId() { return id; }
    public String getMunicipalityCode() { return municipalityCode; }
    public LocalDate getDate() { return date; }
    public String getName() { return name; }
}
