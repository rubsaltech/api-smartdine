package com.rubsaltech.smartdine.menu.dto;

import com.rubsaltech.smartdine.menu.ModifierOption;
import java.util.UUID;

public record ModifierOptionResponse(UUID id, UUID modifierGroupId, String name, long priceDeltaMinor) {
    public static ModifierOptionResponse from(ModifierOption o) {
        return new ModifierOptionResponse(o.getId(), o.getModifierGroup().getId(), o.getName(), o.getPriceDeltaMinor());
    }
}
