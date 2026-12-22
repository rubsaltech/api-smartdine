package com.rubsaltech.smartdine.order.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TaxMathTest {

    @Test
    void exclusiveAddsTaxOnTop() {
        assertThat(TaxMath.lineTax(1000, 1000, false)).isEqualTo(100);   // 10.00 + 10% = 11.00
        assertThat(TaxMath.lineTax(890, 2100, false)).isEqualTo(187);    // 8.90 + 21% = 10.77
    }

    @Test
    void inclusiveTakesTaxOutOfThePrice() {
        assertThat(TaxMath.lineTax(1100, 1000, true)).isEqualTo(100);    // 11.00 incl. 10% -> 1.00 tax
        assertThat(TaxMath.lineTax(1210, 2100, true)).isEqualTo(210);    // 12.10 incl. 21% -> 2.10 tax
        assertThat(TaxMath.lineTax(890, 1000, true)).isEqualTo(81);      // 8.90 incl. 10% -> 0.81 tax
    }

    @Test
    void zeroRateOrAmountHasNoTax() {
        assertThat(TaxMath.lineTax(1000, 0, true)).isZero();
        assertThat(TaxMath.lineTax(0, 1000, false)).isZero();
    }
}
