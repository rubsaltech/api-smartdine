package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A selection rule between two options, e.g. "Add All EXCLUDES Sin Olivas". With no product it is a
 * group-level rule (both options in the same group) that travels with the group to every product;
 * with a product it applies only there and may span the product's groups.
 */
@Getter
@Setter
@Entity
@Table(name = "modifier_rule")
public class ModifierRule extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "menu_version_id", nullable = false, updatable = false)
    private MenuVersion menuVersion;

    @ManyToOne
    @JoinColumn(name = "product_id", updatable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModifierRuleType ruleType;

    @ManyToOne(optional = false)
    @JoinColumn(name = "option_id", nullable = false)
    private ModifierOption option;

    @ManyToOne(optional = false)
    @JoinColumn(name = "target_option_id", nullable = false)
    private ModifierOption targetOption;
}
