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
 * A reusable set of options (e.g. "Pizza extras"). Attached to any number of products through
 * {@link ProductModifierGroup}; the limits here are defaults each product may override.
 */
@Getter
@Setter
@Entity
@Table(name = "modifier_group")
public class ModifierGroup extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "menu_version_id", nullable = false, updatable = false)
    private MenuVersion menuVersion;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer minSelect = 0;

    @Column(nullable = false)
    private Integer maxSelect = 1;

    @Column(nullable = false)
    private boolean required = false;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
