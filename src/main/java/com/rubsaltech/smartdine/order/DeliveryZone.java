package com.rubsaltech.smartdine.order;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** BO-14: postal zones, fees, minimum value, hours and delivery availability per branch. */
@Getter
@Setter
@Entity
@Table(name = "delivery_zone")
public class DeliveryZone extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @Column(nullable = false)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> postalCodes = new ArrayList<>();

    @Column(nullable = false)
    private Long feeMinor = 0L;

    @Column(nullable = false)
    private Long minimumOrderMinor = 0L;

    @Column(nullable = false)
    private Integer etaMinutes = 30;

    @Column(nullable = false)
    private boolean active = true;
}
