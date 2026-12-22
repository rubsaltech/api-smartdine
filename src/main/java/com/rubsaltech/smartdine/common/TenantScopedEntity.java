package com.rubsaltech.smartdine.common;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

/**
 * Base for every table scoped to a tenant. Hibernate transparently appends
 * {@code tenant_id = :currentTenant} to every select/update/delete and stamps
 * it on insert, driven by {@link com.rubsaltech.smartdine.tenancy.TenantIdentifierResolver}.
 * This is the enforcement point behind the SRS's "tenant isolation enforced
 * server-side; verify with negative tests" requirement.
 */
@Getter
@Setter
@MappedSuperclass
public abstract class TenantScopedEntity extends BaseEntity {

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;
}
