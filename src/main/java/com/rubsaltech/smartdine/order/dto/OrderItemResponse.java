package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.OrderItem;
import com.rubsaltech.smartdine.order.PreparationStatus;
import java.util.List;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        UUID productId,
        String productName,
        long unitPriceMinor,
        int taxRateBps,
        int quantity,
        String notes,
        String station,
        int roundNumber,
        PreparationStatus preparationStatus,
        boolean voided,
        List<OrderItemModifierResponse> modifiers,
        /** Set on products chosen inside a combo: the combo's own line. */
        UUID parentItemId,
        String comboSlotName,
        /** ITEM or COMBO (the combo's own line). */
        String productType,
        /** True when unitPriceMinor already includes tax. */
        boolean taxInclusive) {

    public static OrderItemResponse from(OrderItem item, List<OrderItemModifierResponse> modifiers) {
        return new OrderItemResponse(item.getId(), item.getProduct().getId(), item.getProductNameSnapshot(),
                item.getUnitPriceMinorSnapshot(), item.getTaxRateBpsSnapshot(), item.getQuantity(), item.getNotes(),
                item.getStation(), item.getRoundNumber(), item.getPreparationStatus(), item.isVoided(), modifiers,
                item.getParentItem() != null ? item.getParentItem().getId() : null, item.getComboSlotName(),
                item.getProduct().getProductType().name(), item.isTaxInclusive());
    }
}
