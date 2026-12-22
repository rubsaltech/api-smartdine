package com.rubsaltech.smartdine.pos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;

public record ShiftOpenRequest(
        @NotNull UUID registerDeviceId,
        @NotNull @PositiveOrZero Long openingFloatMinor) {
}
