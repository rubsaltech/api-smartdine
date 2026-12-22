package com.rubsaltech.smartdine.pos;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** POS-10: cash added to or removed from the drawer during a shift; counted in expected cash. */
@Getter
@Setter
@Entity
@Table(name = "shift_cash_movement")
public class ShiftCashMovement extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "shift_id", nullable = false, updatable = false)
    private Shift shift;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false)
    private CashMovementType type;

    @Column(nullable = false)
    private Long amountMinor;

    @Column(nullable = false)
    private String reason;

    @ManyToOne(optional = false)
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    private AppUser createdBy;
}
