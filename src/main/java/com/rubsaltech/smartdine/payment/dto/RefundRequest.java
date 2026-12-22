package com.rubsaltech.smartdine.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RefundRequest(@NotNull @Positive Long amountMinor, @NotBlank String reason) {
}
