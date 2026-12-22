package com.rubsaltech.smartdine.payment.dto;

import com.rubsaltech.smartdine.payment.PaymentAttemptStatus;
import com.rubsaltech.smartdine.payment.PaymentProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * The till/kiosk app talks to the physical terminal itself (POS-06/KSK-07); this
 * endpoint just records the outcome it already observed. idempotencyKey must be
 * stable across retries of the same attempt so a client retry never double-charges.
 */
public record PaymentAttemptRequest(
        @NotBlank String idempotencyKey,
        @NotNull PaymentProvider provider,
        @NotNull @Positive Long amountMinor,
        @NotNull PaymentAttemptStatus status,
        String providerReference) {
}
