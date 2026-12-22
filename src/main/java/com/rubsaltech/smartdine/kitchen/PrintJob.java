package com.rubsaltech.smartdine.kitchen;

import com.rubsaltech.smartdine.common.TenantScopedEntity;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.Device;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** KDS-06: persistent job id so a failed/uncertain print can be reviewed and reprinted, never silently repeated. */
@Getter
@Setter
@Entity
@Table(name = "print_job")
public class PrintJob extends TenantScopedEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "branch_id", nullable = false, updatable = false)
    private Branch branch;

    @ManyToOne
    @JoinColumn(name = "device_id")
    private Device device;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private PrintJobType jobType;

    @Column(nullable = false, updatable = false)
    private String referenceType;

    @Column(nullable = false, updatable = false)
    private UUID referenceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrintJobStatus status = PrintJobStatus.QUEUED;

    @Column(nullable = false)
    private Integer attempts = 0;

    private String lastError;
}
