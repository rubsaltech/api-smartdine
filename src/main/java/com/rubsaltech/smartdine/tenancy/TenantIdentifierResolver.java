package com.rubsaltech.smartdine.tenancy;

import java.util.UUID;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

/**
 * Backs every {@code @TenantId} field (see {@link com.rubsaltech.smartdine.common.TenantScopedEntity}).
 * Hibernate calls this on every flush/query to decide which tenant_id to
 * stamp or filter by. {@link #ROOT_TENANT} is the explicit escape hatch for
 * platform-admin operations that must see across tenants.
 */
@Component
public class TenantIdentifierResolver implements CurrentTenantIdentifierResolver<UUID> {

    public static final UUID ROOT_TENANT = new UUID(0L, 0L);

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        UUID tenantId = TenantContext.getTenantId();
        return tenantId != null ? tenantId : ROOT_TENANT;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }

    @Override
    public boolean isRoot(UUID tenantId) {
        return ROOT_TENANT.equals(tenantId);
    }
}
