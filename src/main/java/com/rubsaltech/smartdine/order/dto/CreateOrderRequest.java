package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.FulfillmentType;
import com.rubsaltech.smartdine.order.OrderSource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(
        @NotNull UUID branchId,
        @NotNull OrderSource source,
        @NotNull FulfillmentType fulfillmentType,
        UUID tableId,
        String customerName,
        String customerPhone,
        @Email String customerEmail,
        String idempotencyKey,
        @Valid DeliveryInfoRequest delivery,
        @NotEmpty @Valid List<OrderItemRequest> items) {
}
