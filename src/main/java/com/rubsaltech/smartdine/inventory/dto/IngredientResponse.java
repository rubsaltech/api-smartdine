package com.rubsaltech.smartdine.inventory.dto;

import com.rubsaltech.smartdine.inventory.Ingredient;
import java.math.BigDecimal;
import java.util.UUID;

public record IngredientResponse(UUID id, String name, String unit, BigDecimal reorderLevel,
                                 Long costPerUnitMinor, boolean active) {
    public static IngredientResponse from(Ingredient i) {
        return new IngredientResponse(i.getId(), i.getName(), i.getUnit(), i.getReorderLevel(),
                i.getCostPerUnitMinor(), i.isActive());
    }
}
