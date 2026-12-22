package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Attaches a reusable {@link ModifierGroup} to a product. Null overrides inherit the group's own
 * limits, so editing the group still changes every product that hasn't customized it.
 */
@Getter
@Setter
@Entity
@Table(name = "product_modifier_group")
public class ProductModifierGroup extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "menu_version_id", nullable = false, updatable = false)
    private MenuVersion menuVersion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @ManyToOne(optional = false)
    @JoinColumn(name = "modifier_group_id", nullable = false, updatable = false)
    private ModifierGroup modifierGroup;

    @Column(nullable = false)
    private Integer sortOrder = 0;

    private Integer minSelectOverride;

    private Integer maxSelectOverride;

    private Boolean requiredOverride;

    public int effectiveMinSelect() {
        return minSelectOverride != null ? minSelectOverride : modifierGroup.getMinSelect();
    }

    public int effectiveMaxSelect() {
        return maxSelectOverride != null ? maxSelectOverride : modifierGroup.getMaxSelect();
    }

    public boolean effectiveRequired() {
        return requiredOverride != null ? requiredOverride : modifierGroup.isRequired();
    }
}
