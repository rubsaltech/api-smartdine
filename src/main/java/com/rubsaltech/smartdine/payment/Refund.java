package com.rubsaltech.smartdine.payment;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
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

/** Amount is enforced not to exceed the captured balance in the service layer (DB alone can't check that). */
@Getter
@Setter
@Entity
@Table(name = "refund")
public class Refund extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "payment_attempt_id", nullable = false, updatable = false)
    private PaymentAttempt paymentAttempt;

    @Column(nullable = false, updatable = false)
    private Long amountMinor;

    @Column(nullable = false, updatable = false)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RefundStatus status = RefundStatus.PENDING;

    @ManyToOne
    @JoinColumn(name = "approved_by")
    private AppUser approvedBy;
}
