package com.checktime.holiday;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MunicipalityCatalogTest {

    static final MunicipalityCatalog catalog = new MunicipalityCatalog();

    @Test
    void loadsAllIneMunicipalities() {
        assertThat(catalog.size()).isGreaterThan(8000);
        assertThat(catalog.find("28079")).hasValueSatisfying(m -> {
            assertThat(m.name()).isEqualTo("Madrid");
            assertThat(m.regionCode()).isEqualTo("ES-MD");
        });
    }

    @Test
    void searchIgnoresAccentsAndCaseAndRanksPrefixFirst() {
        assertThat(catalog.search("malaga", 5)).first()
                .satisfies(m -> assertThat(m.name()).isEqualTo("Málaga"));
        assertThat(catalog.search("SEVILLA", 5)).first()
                .satisfies(m -> assertThat(m.code()).isEqualTo("41091"));
        assertThat(catalog.search("  ", 5)).isEmpty();
    }

    @Test
    void movesIneTrailingArticleToTheFront() {
        assertThat(MunicipalityCatalog.displayName("Rozas de Madrid, Las")).isEqualTo("Las Rozas de Madrid");
        assertThat(MunicipalityCatalog.displayName("Coruña, A")).isEqualTo("A Coruña");
        assertThat(MunicipalityCatalog.displayName("Ametlla del Vallès, L'")).isEqualTo("L'Ametlla del Vallès");
        assertThat(MunicipalityCatalog.displayName("Alicante/Alacant")).isEqualTo("Alicante/Alacant");
        assertThat(catalog.search("las rozas", 3)).extracting(Municipality::name).contains("Las Rozas de Madrid");
    }
}
