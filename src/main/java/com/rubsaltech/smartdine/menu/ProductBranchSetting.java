package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** BO-05: branch/channel prices, taxes and sold-out status, with effective dating. */
@Getter
@Setter
@Entity
@Table(name = "product_branch_setting")
public class ProductBranchSetting extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @Column(nullable = false)
    private Long priceMinor;

    @Column(nullable = false)
    private Integer taxRateBps = 0;

    @Column(nullable = false)
    private boolean tillEnabled = true;

    @Column(nullable = false)
    private boolean kioskEnabled = true;

    @Column(nullable = false)
    private boolean onlineEnabled = true;

    @Column(nullable = false)
    private boolean soldOut = false;

    @Column(nullable = false)
    private Instant effectiveFrom = Instant.now();

    private Instant effectiveTo;
}
