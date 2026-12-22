package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.DeliveryStatus;
import jakarta.validation.constraints.NotNull;

public record DeliveryStatusUpdateRequest(@NotNull DeliveryStatus status, String failureReason, Long collectedAmountMinor) {
}
