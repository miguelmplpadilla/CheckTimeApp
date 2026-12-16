package com.checktime.company;

import jakarta.persistence.*;

/** Ajustes de la empresa. De momento hay una sola empresa (id = 1). */
@Entity
@Table(name = "company_settings")
public class CompanySettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    /** Municipio (codigo INE) donde esta la empresa; determina los festivos autonomicos y locales. */
    @Column(length = 5)
    private String municipalityCode;

    public Long getId() { return id; }
    public String getMunicipalityCode() { return municipalityCode; }
    public void setMunicipalityCode(String municipalityCode) { this.municipalityCode = municipalityCode; }
}
