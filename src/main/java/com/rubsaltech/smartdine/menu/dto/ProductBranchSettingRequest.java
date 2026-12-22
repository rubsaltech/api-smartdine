package com.rubsaltech.smartdine.menu.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;

public record ProductBranchSettingRequest(
        @NotNull UUID branchId,
        @NotNull UUID productId,
        @NotNull @PositiveOrZero Long priceMinor,
        @PositiveOrZero int taxRateBps,
        boolean tillEnabled,
        boolean kioskEnabled,
        boolean onlineEnabled,
        boolean soldOut) {
}
