package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "modifier_option")
public class ModifierOption extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "modifier_group_id", nullable = false, updatable = false)
    private ModifierGroup modifierGroup;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Long priceDeltaMinor = 0L;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
