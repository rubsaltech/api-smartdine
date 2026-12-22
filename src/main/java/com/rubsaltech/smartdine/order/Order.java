package com.rubsaltech.smartdine.order;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.pos.RestaurantTable;
import com.rubsaltech.smartdine.pos.Shift;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "orders")
public class Order extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @Column(nullable = false, updatable = false)
    private LocalDate businessDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private OrderSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FulfillmentType fulfillmentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    private String token;

    /** Customer-facing reference ("SD-10458"), unique per business; used to track the order. */
    @Column(nullable = false, updatable = false, length = 16)
    private String reference;

    @ManyToOne
    @JoinColumn(name = "table_id")
    private RestaurantTable table;

    @ManyToOne
    @JoinColumn(name = "shift_id")
    private Shift shift;

    private String customerName;
    private String customerPhone;
    private String customerEmail;

    @Column(nullable = false)
    private Long subtotalMinor = 0L;

    @Column(nullable = false)
    private Long discountMinor = 0L;

    @Column(nullable = false)
    private Long taxMinor = 0L;

    @Column(nullable = false)
    private Long totalMinor = 0L;

    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    /** Guards WEB-06's "repeated submission does not duplicate order" - null for staff-entered POS orders. */
    @Column(unique = true)
    private String idempotencyKey;

    private String rejectionReason;

    private Instant acceptedAt;
    private Instant rejectedAt;
    private Instant completedAt;
    private Instant cancelledAt;
}
