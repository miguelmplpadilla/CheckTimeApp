package com.checktime.company;

import com.checktime.holiday.Municipality;
import com.checktime.holiday.MunicipalityCatalog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CompanyServiceTest {

    @Autowired
    CompanySettingsRepository settings;
    @Autowired
    MunicipalityCatalog catalog;
    @Autowired
    CompanyService service;

    @Test
    void defaultsToValencia() {
        assertThat(service.location()).hasValueSatisfying(m -> {
            assertThat(m.code()).isEqualTo("46250");
            assertThat(m.name()).isEqualTo("València");
            assertThat(m.regionCode()).isEqualTo("ES-VC");
        });
    }

    @Test
    void savedLocationReplacesTheDefault() {
        Municipality sevilla = service.setLocation("41091");
        assertThat(sevilla.name()).isEqualTo("Sevilla");
        assertThat(service.location()).map(Municipality::code).hasValue("41091");
        assertThatThrownBy(() -> service.setLocation("99999")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void searchingValenciaFindsTheCityFirst() {
        assertThat(catalog.search("valencia", 5)).first()
                .satisfies(m -> assertThat(m.code()).isEqualTo("46250"));
    }
}
