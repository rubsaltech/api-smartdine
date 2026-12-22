package com.rubsaltech.smartdine.order;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.kitchen.KitchenTicket;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.platform.AppUser;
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

@Getter
@Setter
@Entity
@Table(name = "order_item")
public class OrderItem extends TenantScopedEntity {

    /** order_item.branch_id is NOT NULL in V1; denormalized from the order for branch-scoped queries. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private com.rubsaltech.smartdine.platform.Branch branch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    /** Snapshots: existing orders must retain the price/tax in effect when placed, per BO-05. */
    @Column(nullable = false, updatable = false)
    private String productNameSnapshot;

    @Column(nullable = false, updatable = false)
    private Long unitPriceMinorSnapshot;

    @Column(nullable = false, updatable = false)
    private Integer taxRateBpsSnapshot = 0;

    /** Whether the line's price already contained tax when it was ordered. */
    @Column(name = "tax_inclusive", nullable = false, updatable = false)
    private boolean taxInclusive = false;

    @Column(nullable = false)
    private Integer quantity = 1;

    private String notes;

    private String station;

    @Column(nullable = false)
    private Integer roundNumber = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PreparationStatus preparationStatus = PreparationStatus.NOT_FIRED;

    @ManyToOne
    @JoinColumn(name = "kitchen_ticket_id")
    private KitchenTicket kitchenTicket;

    private Instant firedAt;
    private Instant readyAt;
    private Instant servedAt;

    @Column(nullable = false)
    private boolean voided = false;

    private String voidReason;

    @ManyToOne
    @JoinColumn(name = "voided_by")
    private AppUser voidedBy;

    private Instant voidedAt;

    /** Set on the products chosen inside a combo; points at the combo's own (priced) line. */
    @ManyToOne
    @JoinColumn(name = "parent_item_id", updatable = false)
    private OrderItem parentItem;

    /** For combo children: which slot they fill ("Bebida"), shown to the kitchen and on receipts. */
    @Column(name = "combo_slot_name", length = 100, updatable = false)
    private String comboSlotName;

    /** A combo's own line: priced, but prepared through its children, so it never goes to a kitchen ticket. */
    public boolean isComboHeader() {
        return parentItem == null && product != null && product.isCombo();
    }
}
