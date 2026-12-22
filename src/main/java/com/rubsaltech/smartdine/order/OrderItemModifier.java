package com.rubsaltech.smartdine.order;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.menu.ModifierOption;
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
@Table(name = "order_item_modifier")
public class OrderItemModifier extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_item_id", nullable = false, updatable = false)
    private OrderItem orderItem;

    @ManyToOne(optional = false)
    @JoinColumn(name = "modifier_option_id", nullable = false, updatable = false)
    private ModifierOption modifierOption;

    @Column(nullable = false, updatable = false)
    private String nameSnapshot;

    @Column(nullable = false, updatable = false)
    private Long priceDeltaMinorSnapshot = 0L;
}
