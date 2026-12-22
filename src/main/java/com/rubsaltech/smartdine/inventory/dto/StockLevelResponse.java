package com.rubsaltech.smartdine.inventory.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** status: OK, LOW (at or below reorder level) or OUT (zero or less). */
public record StockLevelResponse(UUID ingredientId, String name, String unit, BigDecimal currentStock,
                                 BigDecimal reorderLevel, Long costPerUnitMinor, boolean active, String status) {
}
