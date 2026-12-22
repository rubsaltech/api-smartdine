package com.rubsaltech.smartdine.menu;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "product")
public class Product extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "menu_version_id", nullable = false, updatable = false)
    private MenuVersion menuVersion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, String> translations = new HashMap<>();

    private String description;

    private String imageUrl;

    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 10)
    private ProductType productType = ProductType.ITEM;

    public boolean isCombo() {
        return productType == ProductType.COMBO;
    }

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> allergens = new ArrayList<>();

    /** Tenant catalog default; actual charged price/tax comes from {@link ProductBranchSetting}. */
    @Column(nullable = false)
    private Long basePriceMinor;

    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    @Column(nullable = false)
    private Integer sortOrder = 0;

    /** KDS-01: which kitchen station prepares this item (e.g. GRILL, BAR, KITCHEN). */
    @Column(nullable = false)
    private String defaultStation = "KITCHEN";

    /** Tax rate asked when the product is added (basis points: 1000 = 10%); branch prices use it. */
    @Column(name = "tax_rate_bps")
    private Integer taxRateBps;

    /** True: the price already includes tax. False: tax is added on top of the price. */
    @Column(name = "tax_inclusive", nullable = false)
    private boolean taxInclusive = false;
}
