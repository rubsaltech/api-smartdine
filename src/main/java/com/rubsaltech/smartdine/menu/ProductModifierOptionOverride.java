package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Product-specific price (null = the option's own price) and availability for one option. */
@Getter
@Setter
@Entity
@Table(name = "product_modifier_option_override")
public class ProductModifierOptionOverride extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_modifier_group_id", nullable = false, updatable = false)
    private ProductModifierGroup productModifierGroup;

    @ManyToOne(optional = false)
    @JoinColumn(name = "modifier_option_id", nullable = false, updatable = false)
    private ModifierOption modifierOption;

    private Long priceDeltaMinor;

    @Column(nullable = false)
    private boolean enabled = true;
}
