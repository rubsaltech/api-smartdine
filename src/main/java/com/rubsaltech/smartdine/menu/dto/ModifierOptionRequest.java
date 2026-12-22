package com.rubsaltech.smartdine.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ModifierOptionRequest(
        @NotNull UUID modifierGroupId,
        @NotBlank String name,
        long priceDeltaMinor,
        Integer sortOrder) {
}
