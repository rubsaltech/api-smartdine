package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.DeliveryDetails;
import com.rubsaltech.smartdine.order.DeliveryStatus;
import java.time.Instant;
import java.util.UUID;

public record DeliveryDetailsResponse(
        UUID id, UUID orderId, String address, String contactName, String contactPhone,
        String postalCode, String notes,
        long feeMinor, DeliveryStatus status, Instant dispatchedAt, Instant deliveredAt,
        Instant failedAt, String failureReason, Long collectedAmountMinor) {

    public static DeliveryDetailsResponse from(DeliveryDetails d) {
        return new DeliveryDetailsResponse(d.getId(), d.getOrder().getId(), d.getAddress(), d.getContactName(),
                d.getContactPhone(), d.getPostalCode(), d.getNotes(), d.getFeeMinor(), d.getStatus(), d.getDispatchedAt(), d.getDeliveredAt(),
                d.getFailedAt(), d.getFailureReason(), d.getCollectedAmountMinor());
    }
}
