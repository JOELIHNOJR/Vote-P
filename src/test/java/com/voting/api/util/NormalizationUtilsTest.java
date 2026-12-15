package com.voting.api.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NormalizationUtilsTest {

    @Test
    void normalizeName_removesAccentsCollapsesSpacesAndLowercases() {
        assertThat(NormalizationUtils.normalizeName("  María   José  Pérez "))
                .isEqualTo("maria jose perez");
    }

    @Test
    void normalizeEmail_trimsAndLowercases() {
        assertThat(NormalizationUtils.normalizeEmail("  Ana.Perez@Mail.COM "))
                .isEqualTo("ana.perez@mail.com");
    }
}
