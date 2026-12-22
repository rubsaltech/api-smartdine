package com.rubsaltech.smartdine.payment.dto;

import com.rubsaltech.smartdine.payment.Refund;
import com.rubsaltech.smartdine.payment.RefundStatus;
import java.util.UUID;

public record RefundResponse(UUID id, UUID paymentAttemptId, long amountMinor, String reason, RefundStatus status) {
    public static RefundResponse from(Refund refund) {
        return new RefundResponse(refund.getId(), refund.getPaymentAttempt().getId(), refund.getAmountMinor(),
                refund.getReason(), refund.getStatus());
    }
}
