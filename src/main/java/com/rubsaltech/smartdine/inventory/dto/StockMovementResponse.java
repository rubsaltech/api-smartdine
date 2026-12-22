package com.rubsaltech.smartdine.inventory.dto;

import com.rubsaltech.smartdine.inventory.StockMovement;
import com.rubsaltech.smartdine.inventory.StockMovementType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockMovementResponse(UUID id, UUID branchId, UUID ingredientId, String ingredientName, String unit,
                                    StockMovementType type, BigDecimal quantity, String reason,
                                    String createdByName, Instant createdAt) {
    public static StockMovementResponse from(StockMovement m) {
        return new StockMovementResponse(m.getId(), m.getBranch().getId(), m.getIngredient().getId(),
                m.getIngredient().getName(), m.getIngredient().getUnit(), m.getMovementType(), m.getQuantity(),
                m.getReason(), m.getCreatedBy() != null ? m.getCreatedBy().getFullName() : null, m.getCreatedAt());
    }
}
