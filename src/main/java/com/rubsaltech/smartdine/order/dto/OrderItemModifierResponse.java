package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.OrderItemModifier;
import java.util.UUID;

public record OrderItemModifierResponse(UUID id, UUID modifierOptionId, String name, long priceDeltaMinor) {
    public static OrderItemModifierResponse from(OrderItemModifier m) {
        return new OrderItemModifierResponse(m.getId(), m.getModifierOption().getId(), m.getNameSnapshot(),
                m.getPriceDeltaMinorSnapshot());
    }
}
