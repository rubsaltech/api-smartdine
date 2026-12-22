package com.rubsaltech.smartdine.order;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** POS-14: restaurant-managed delivery, no driver app. Delivered does not imply paid. */
@Getter
@Setter
@Entity
@Table(name = "delivery_details")
public class DeliveryDetails extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @OneToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false, unique = true)
    private Order order;

    @ManyToOne
    @JoinColumn(name = "delivery_zone_id")
    private DeliveryZone deliveryZone;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String contactName;

    @Column(nullable = false)
    private String contactPhone;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Column(length = 300)
    private String notes;

    @Column(nullable = false)
    private Long feeMinor = 0L;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryStatus status = DeliveryStatus.PENDING;

    private Instant dispatchedAt;

    @ManyToOne
    @JoinColumn(name = "dispatched_by")
    private AppUser dispatchedBy;

    private Instant deliveredAt;
    private Instant failedAt;
    private String failureReason;

    /** Actual cash/card collected on delivery - recorded separately from the order's own payment trail. */
    private Long collectedAmountMinor;
    private Instant collectedAt;

    @ManyToOne
    @JoinColumn(name = "collected_by")
    private AppUser collectedBy;

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
