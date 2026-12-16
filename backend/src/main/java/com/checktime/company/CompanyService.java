package com.checktime.company;

import com.checktime.holiday.Municipality;
import com.checktime.holiday.MunicipalityCatalog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class CompanyService {

    private final CompanySettingsRepository settings;
    private final MunicipalityCatalog municipalities;
    private final String defaultMunicipalityCode;

    public CompanyService(CompanySettingsRepository settings, MunicipalityCatalog municipalities,
                          @Value("${checktime.company.default-municipality:46250}") String defaultMunicipalityCode) {
        this.settings = settings;
        this.municipalities = municipalities;
        this.defaultMunicipalityCode = defaultMunicipalityCode;
    }

    /** Municipio guardado de la empresa o, si no hay ninguno, el configurado por defecto (Valencia). */
    @Transactional(readOnly = true)
    public Optional<Municipality> location() {
        String code = settings.findById(CompanySettings.SINGLETON_ID)
                .map(CompanySettings::getMunicipalityCode)
                .orElse(defaultMunicipalityCode);
        return municipalities.find(code);
    }

    public Municipality setLocation(String municipalityCode) {
        Municipality m = municipalities.find(municipalityCode)
                .orElseThrow(() -> new IllegalArgumentException("Municipio desconocido: " + municipalityCode));
        CompanySettings s = settings.findById(CompanySettings.SINGLETON_ID).orElseGet(CompanySettings::new);
        s.setMunicipalityCode(m.code());
        settings.save(s);
        return m;
    }
}
