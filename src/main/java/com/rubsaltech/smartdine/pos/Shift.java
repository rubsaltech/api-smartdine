package com.rubsaltech.smartdine.pos;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.Device;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** POS-01 open / POS-10 close. One open shift per register, enforced by a partial unique index. */
@Getter
@Setter
@Entity
@Table(name = "shift")
public class Shift extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @ManyToOne
    @JoinColumn(name = "register_device_id")
    private Device registerDevice;

    @ManyToOne(optional = false)
    @JoinColumn(name = "opened_by", nullable = false, updatable = false)
    private AppUser openedBy;

    @Column(nullable = false)
    private Long openingFloatMinor = 0L;

    @Column(nullable = false)
    private Instant openedAt = Instant.now();

    @ManyToOne
    @JoinColumn(name = "closed_by")
    private AppUser closedBy;

    private Instant closedAt;

    private Long expectedCashMinor;

    private Long countedCashMinor;

    private Long varianceMinor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShiftStatus status = ShiftStatus.OPEN;
}
