package com.rubsaltech.smartdine.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.UUID;

public record OrderItemRequest(
        @NotNull UUID productId,
        @Positive int quantity,
        String notes,
        List<UUID> modifierOptionIds,
        /** Combos only: what fills each slot, for ONE combo (multiplied by quantity). */
        @jakarta.validation.Valid List<ComboSelectionRequest> comboSelections) {

    /**
     * One product chosen for a combo slot. modifierOptionIds are that product's own options
     * (e.g. the burger's "Extra Queso"); they apply to each of the {@code quantity} units.
     */
    public record ComboSelectionRequest(@NotNull UUID slotId, @NotNull UUID productId,
                                        @jakarta.validation.constraints.Min(1) int quantity,
                                        List<UUID> modifierOptionIds) {
        public ComboSelectionRequest(UUID slotId, UUID productId, int quantity) {
            this(slotId, productId, quantity, null);
        }

        public List<UUID> modifierOptionIdsOrEmpty() {
            return modifierOptionIds == null ? List.of() : modifierOptionIds;
        }
    }
}
