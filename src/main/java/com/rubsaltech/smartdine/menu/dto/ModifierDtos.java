package com.rubsaltech.smartdine.menu.dto;

import com.rubsaltech.smartdine.menu.ModifierRuleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import java.util.UUID;

/** Shapes for linking reusable modifier groups to products, product overrides and selection rules. */
public final class ModifierDtos {

    private ModifierDtos() {
    }

    /** Attach a group to a product, or update the link. Null overrides inherit the group's defaults. */
    public record ProductModifierLinkRequest(
            Integer sortOrder,
            @PositiveOrZero Integer minSelectOverride,
            @PositiveOrZero Integer maxSelectOverride,
            Boolean requiredOverride,
            @Valid List<OptionOverrideRequest> optionOverrides) {}

    /** priceDeltaMinor null = the option's own price. */
    public record OptionOverrideRequest(@NotNull UUID optionId, Long priceDeltaMinor, boolean enabled) {}

    public record OptionOverrideView(UUID optionId, String name, long defaultPriceDeltaMinor,
                                     Long priceDeltaMinorOverride, boolean enabled) {}

    public record ProductModifierLinkView(
            UUID id, UUID productId, String productName, UUID modifierGroupId, String groupName, int sortOrder,
            Integer minSelectOverride, Integer maxSelectOverride, Boolean requiredOverride,
            int effectiveMinSelect, int effectiveMaxSelect, boolean effectiveRequired,
            List<OptionOverrideView> options) {}

    /** productId null = group-level rule, applied on every product that offers both options. */
    public record ModifierRuleRequest(@NotNull ModifierRuleType type, @NotNull UUID optionId,
                                      @NotNull UUID targetOptionId, UUID productId) {}

    public record ModifierRuleView(UUID id, ModifierRuleType type, UUID optionId, String optionName, UUID optionGroupId,
                                   UUID targetOptionId, String targetOptionName, UUID targetGroupId,
                                   UUID productId, String productName) {}

    public record LinkedProduct(UUID id, String name) {}

    public record ModifierGroupView(UUID id, String name, int minSelect, int maxSelect, boolean required, int sortOrder,
                                    int optionCount, int ruleCount, List<LinkedProduct> products) {}
}
