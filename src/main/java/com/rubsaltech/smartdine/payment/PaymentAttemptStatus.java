package com.rubsaltech.smartdine.payment;

/** A single transaction's status, distinct from the order-level aggregate {@code PaymentStatus}. */
public enum PaymentAttemptStatus {
    PENDING,
    APPROVED,
    DECLINED,
    FAILED,
    UNKNOWN
}
