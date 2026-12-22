package com.rubsaltech.smartdine.payment.dto;

import com.rubsaltech.smartdine.payment.PaymentAttempt;
import com.rubsaltech.smartdine.payment.PaymentAttemptStatus;
import com.rubsaltech.smartdine.payment.PaymentProvider;
import java.util.UUID;

public record PaymentAttemptResponse(
        UUID id, UUID orderId, String idempotencyKey, PaymentProvider provider,
        long amountMinor, PaymentAttemptStatus status, String providerReference) {

    public static PaymentAttemptResponse from(PaymentAttempt attempt) {
        return new PaymentAttemptResponse(attempt.getId(), attempt.getOrder().getId(), attempt.getIdempotencyKey(),
                attempt.getProvider(), attempt.getAmountMinor(), attempt.getStatus(), attempt.getProviderReference());
    }
}
