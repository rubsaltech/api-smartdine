package com.rubsaltech.smartdine.payment;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Idempotency key is unique so a retried request (e.g. a kiosk double-tap or a
 * client retry after a timeout) never charges twice, per the SRS payment
 * contract: "Payment attempts have unique idempotency keys ... UNKNOWN requires
 * status inquiry before retry."
 */
@Getter
@Setter
@Entity
@Table(name = "payment_attempt")
public class PaymentAttempt extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Column(nullable = false, unique = true, updatable = false)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private PaymentProvider provider;

    private String providerReference;

    @Column(nullable = false, updatable = false)
    private Long amountMinor;

    @Column(nullable = false, updatable = false, length = 3)
    private String currency = "EUR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentAttemptStatus status = PaymentAttemptStatus.PENDING;

    @ManyToOne
    @JoinColumn(name = "requested_by")
    private AppUser requestedBy;
}
