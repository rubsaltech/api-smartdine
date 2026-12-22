package com.rubsaltech.smartdine.pos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ShiftCloseRequest(@NotNull @PositiveOrZero Long countedCashMinor) {
}
