package com.rubsaltech.smartdine.order.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Tracking matches the phone the customer ordered with, however they type it. */
class PhoneMatchTest {

    @Test
    void sameDigitsInAnyFormatMatch() {
        assertThat(OrderService.samePhone("+34 612 345 678", "612345678")).isTrue();
        assertThat(OrderService.samePhone("612345678", "+34-612-345-678")).isTrue();
        assertThat(OrderService.samePhone("600111222", "600 111 222")).isTrue();
    }

    @Test
    void differentOrTooShortNumbersDoNotMatch() {
        assertThat(OrderService.samePhone("612345678", "612345679")).isFalse();
        assertThat(OrderService.samePhone("612345678", "45678")).isFalse();
        assertThat(OrderService.samePhone(null, "612345678")).isFalse();
        assertThat(OrderService.samePhone("612345678", "")).isFalse();
    }
}
