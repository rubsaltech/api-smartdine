package com.rubsaltech.smartdine.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Request/response shapes for editing the draft catalog from the Back Office. */
public final class MenuEditDtos {

    private MenuEditDtos() {
    }

    public record CategoryUpdateRequest(@NotBlank @Size(max = 200) String name, Integer sortOrder) {}

    public record ModifierGroupUpdateRequest(
            @NotBlank @Size(max = 200) String name,
            @PositiveOrZero int minSelect,
            @PositiveOrZero int maxSelect,
            boolean required) {}

    public record ModifierOptionUpdateRequest(@NotBlank @Size(max = 200) String name, long priceDeltaMinor) {}

    public record BranchSettingView(UUID branchId, long priceMinor, int taxRateBps, boolean tillEnabled,
                                    boolean kioskEnabled, boolean onlineEnabled, boolean soldOut) {}

    /** A draft product with its per-branch price/availability, for the Menu Items table. */
    public record ProductOverview(UUID id, UUID categoryId, String name, String description, String imageUrl,
                                  long basePriceMinor, String currency, String defaultStation, int sortOrder,
                                  int modifierGroupCount, List<BranchSettingView> branchSettings,
                                  com.rubsaltech.smartdine.menu.ProductType productType, int comboSlotCount,
                                  Integer taxRateBps, boolean taxInclusive) {}
}
