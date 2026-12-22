package com.rubsaltech.smartdine.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

public record DeliveryZoneRequest(
        @NotBlank String name,
        @NotNull List<String> postalCodes,
        @NotNull @PositiveOrZero Long feeMinor,
        @NotNull @PositiveOrZero Long minimumOrderMinor,
        @NotNull @PositiveOrZero Integer etaMinutes,
        boolean active) {
}
