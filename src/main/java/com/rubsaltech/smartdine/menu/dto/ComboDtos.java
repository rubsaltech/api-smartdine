package com.rubsaltech.smartdine.menu.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Combo ("menú") content as the back office edits it: slots filled from existing menu products. */
public final class ComboDtos {

    private ComboDtos() {
    }

    public record ComboOptionRequest(@NotNull UUID productId, @PositiveOrZero Long upchargeMinor) {}

    public record ComboSlotRequest(@NotBlank @Size(max = 100) String name, @NotNull @Min(1) @Max(20) Integer quantity,
                                   @NotEmpty @Size(max = 100) @Valid List<ComboOptionRequest> options) {}

    /** Replaces the combo's whole content in one go (the draft is the unit of editing). */
    public record ComboRequest(@NotEmpty @Size(max = 10) @Valid List<ComboSlotRequest> slots) {}

    public record ComboOptionView(UUID id, UUID productId, String productName, long basePriceMinor, long upchargeMinor) {}

    public record ComboSlotView(UUID id, String name, int quantity, List<ComboOptionView> options) {}

    public record ComboView(UUID productId, String productName, List<ComboSlotView> slots) {}
}
