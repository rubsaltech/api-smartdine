package com.rubsaltech.smartdine.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record IngredientRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 20) String unit,
        @PositiveOrZero BigDecimal reorderLevel,
        @PositiveOrZero Long costPerUnitMinor,
        Boolean active) {
}
