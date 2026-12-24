package com.revanth.insurance.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MaskingUtilTest {

    @Test
    void keepsOnlyLastFourCharacters() {
        assertThat(MaskingUtil.mask("ABCDE1234F")).isEqualTo("******234F");
        assertThat(MaskingUtil.mask("9876543210")).isEqualTo("******3210");
    }

    @Test
    void shortAndNullValues() {
        assertThat(MaskingUtil.mask("123")).isEqualTo("****");
        assertThat(MaskingUtil.mask(null)).isNull();
    }
}
