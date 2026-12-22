package com.rubsaltech.smartdine.menu.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record PublicMenuView(UUID branchId, int menuVersionNumber, List<CategoryView> categories) {

    public record CategoryView(UUID id, String name, Map<String, String> translations, List<ProductView> products) {}

    public record ProductView(
            UUID id,
            String name,
            Map<String, String> translations,
            String description,
            String imageUrl,
            List<String> allergens,
            long priceMinor,
            int taxRateBps,
            String currency,
            List<ModifierGroupView> modifierGroups,
            List<ModifierRuleView> modifierRules,
            /** ITEM or COMBO. */
            String productType,
            /** Combos only (omitted for items): the parts the customer fills, e.g. "Bebida" x1. */
            List<ComboSlotView> comboSlots,
            /** True: priceMinor already includes tax; false: tax is added on top. */
            boolean taxInclusive) {}

    /** Pick exactly {@code quantity} products (repeats allowed) from {@code options}. */
    public record ComboSlotView(UUID id, String name, int quantity, List<ComboChoiceView> options) {}

    /** An existing menu product offered in a combo slot; upchargeMinor is added per unit chosen. */
    public record ComboChoiceView(UUID productId, String name, String description, String imageUrl, long upchargeMinor,
                                  /** The product's own options, chosen per unit inside the combo (e.g. burger extras). */
                                  List<ModifierGroupView> modifierGroups,
                                  List<ModifierRuleView> modifierRules) {}

    public record ModifierGroupView(
            UUID id, String name, int minSelect, int maxSelect, boolean required, List<ModifierOptionView> options) {}

    public record ModifierOptionView(UUID id, String name, long priceDeltaMinor) {}

    /**
     * EXCLUDES: optionId and targetOptionId can't both be selected (either way round).
     * REQUIRES: optionId can only be selected while targetOptionId is selected.
     */
    public record ModifierRuleView(String type, UUID optionId, UUID targetOptionId) {}
}
