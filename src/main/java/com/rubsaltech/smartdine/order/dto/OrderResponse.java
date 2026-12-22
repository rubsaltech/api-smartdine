package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.FulfillmentType;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.order.OrderSource;
import com.rubsaltech.smartdine.order.OrderStatus;
import com.rubsaltech.smartdine.order.PaymentStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID branchId,
        LocalDate businessDate,
        OrderSource source,
        FulfillmentType fulfillmentType,
        OrderStatus status,
        PaymentStatus paymentStatus,
        String token,
        UUID tableId,
        String customerName,
        String customerPhone,
        String customerEmail,
        long subtotalMinor,
        long discountMinor,
        long taxMinor,
        long totalMinor,
        String currency,
        String rejectionReason,
        Instant acceptedAt,
        Instant rejectedAt,
        Instant completedAt,
        Instant cancelledAt,
        List<OrderItemResponse> items,
        Instant createdAt,
        /** Customer-facing reference, e.g. "SD-10458". */
        String reference) {

    public static OrderResponse from(Order order, List<OrderItemResponse> items) {
        return new OrderResponse(
                order.getId(), order.getBranch().getId(), order.getBusinessDate(), order.getSource(),
                order.getFulfillmentType(), order.getStatus(), order.getPaymentStatus(), order.getToken(),
                order.getTable() != null ? order.getTable().getId() : null,
                order.getCustomerName(), order.getCustomerPhone(), order.getCustomerEmail(),
                order.getSubtotalMinor(), order.getDiscountMinor(), order.getTaxMinor(), order.getTotalMinor(),
                order.getCurrency(), order.getRejectionReason(), order.getAcceptedAt(), order.getRejectedAt(),
                order.getCompletedAt(), order.getCancelledAt(), items, order.getCreatedAt(), order.getReference());
    }
}
