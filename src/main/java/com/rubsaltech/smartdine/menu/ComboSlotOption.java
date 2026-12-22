package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** An existing menu product allowed in a combo slot, with an optional extra charge per unit. */
@Getter
@Setter
@Entity
@Table(name = "combo_slot_option")
public class ComboSlotOption extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "combo_slot_id", nullable = false, updatable = false)
    private ComboSlot slot;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "upcharge_minor", nullable = false)
    private Long upchargeMinor = 0L;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
