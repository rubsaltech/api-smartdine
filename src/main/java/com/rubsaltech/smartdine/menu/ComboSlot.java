package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** One part of a combo, e.g. "Pizzas" x2 or "Bebida" x1, chosen from its {@link ComboSlotOption}s. */
@Getter
@Setter
@Entity
@Table(name = "combo_slot")
public class ComboSlot extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "menu_version_id", nullable = false, updatable = false)
    private MenuVersion menuVersion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "combo_product_id", nullable = false, updatable = false)
    private Product comboProduct;

    @Column(nullable = false, length = 100)
    private String name;

    /** How many products the customer picks for this slot (they may mix, e.g. 1 Margherita + 1 Pepperoni). */
    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
