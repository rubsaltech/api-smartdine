package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.DeliveryStatus;
import com.rubsaltech.smartdine.order.FulfillmentType;
import com.rubsaltech.smartdine.order.OrderStatus;
import com.rubsaltech.smartdine.order.PaymentStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * What a customer sees when tracking their order: the steps with their times, what they ordered and
 * what to pay. Step times are null until the step happens.
 */
public record OrderTrackingView(
        String reference,
        OrderStatus status,
        FulfillmentType fulfillmentType,
        String rejectionReason,
        Instant acceptedAt,
        Instant rejectedAt,
        Instant completedAt,
        DeliveryStatus deliveryStatus,
        UUID orderId,
        String branchName,
        Instant createdAt,
        /** First item sent to the kitchen. */
        Instant preparingAt,
        /** Every item ready. */
        Instant readyAt,
        Instant dispatchedAt,
        Instant deliveredAt,
        Instant cancelledAt,
        long subtotalMinor,
        long taxMinor,
        long totalMinor,
        long deliveryFeeMinor,
        String currency,
        PaymentStatus paymentStatus,
        /** Expected minutes, e.g. "30-40" (delivery zone) or the branch's prep time for pickup. */
        String etaMinutes,
        String deliveryAddress,
        List<Line> items) {

    /** A line as ordered: "Menú Burger" with details such as "Burger (Al punto)", "Coke". */
    public record Line(String name, int quantity, List<String> details) {}
}
