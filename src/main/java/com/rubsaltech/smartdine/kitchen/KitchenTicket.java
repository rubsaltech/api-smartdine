package com.rubsaltech.smartdine.kitchen;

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
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** KDS-01: one ticket per station per fired round. */
@Getter
@Setter
@Entity
@Table(name = "kitchen_ticket")
public class KitchenTicket extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Column(nullable = false, updatable = false)
    private String station;

    @Column(nullable = false, updatable = false)
    private Integer roundNumber = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private KitchenTicketStatus status = KitchenTicketStatus.PENDING;

    @Column(nullable = false)
    private Instant firedAt = Instant.now();

    private Instant bumpedAt;

    @ManyToOne
    @JoinColumn(name = "bumped_by")
    private AppUser bumpedBy;

    private Instant recalledAt;

    @ManyToOne
    @JoinColumn(name = "recalled_by")
    private AppUser recalledBy;

    private String recallReason;
}
