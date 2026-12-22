package com.rubsaltech.smartdine.order;

/** SRS §256: order-level aggregate payment state (not a single attempt's state). */
public enum PaymentStatus {
    UNPAID,
    PENDING,
    PARTIAL,
    PAID,
    FAILED,
    UNKNOWN,
    PARTIALLY_REFUNDED,
    REFUNDED
}
