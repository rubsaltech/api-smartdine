package com.rubsaltech.smartdine.platform;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "branch")
public class Branch extends TenantScopedEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String timezone = "Europe/Madrid";

    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BranchStatus status = BranchStatus.OPEN;

    @Column(nullable = false)
    private LocalTime businessDayStartLocalTime = LocalTime.of(4, 0);

    private String imageUrl;

    /** BO-11: online ordering settings for this branch (see OnlineOrderingSettings for the keys). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> onlineSettings = new HashMap<>();
}
