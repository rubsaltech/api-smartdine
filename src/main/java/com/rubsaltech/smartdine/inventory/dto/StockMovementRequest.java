package com.rubsaltech.smartdine.inventory.dto;

import com.rubsaltech.smartdine.inventory.StockMovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * PURCHASE (stock received, quantity > 0), WASTAGE (quantity > 0, booked as stock out) or
 * ADJUSTMENT (signed correction, e.g. -3 after a count).
 */
public record StockMovementRequest(
        @NotNull UUID branchId,
        @NotNull StockMovementType type,
        @NotNull BigDecimal quantity,
        @Size(max = 500) String reason) {
}
