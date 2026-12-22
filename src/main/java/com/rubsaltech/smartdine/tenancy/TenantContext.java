package com.rubsaltech.smartdine.tenancy;

import java.util.UUID;

/**
 * Request-scoped (thread-local) identity set by the JWT auth filter after a
 * token is validated, and cleared at the end of every request. This is the
 * single source of truth {@link TenantIdentifierResolver} reads from, and the
 * value every service uses to scope branch-level checks.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<UUID> BRANCH_ID = new ThreadLocal<>();
    private static final ThreadLocal<UUID> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<UUID> DEVICE_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(UUID tenantId, UUID branchId, UUID userId, UUID deviceId) {
        TENANT_ID.set(tenantId);
        BRANCH_ID.set(branchId);
        USER_ID.set(userId);
        DEVICE_ID.set(deviceId);
    }

    public static UUID getTenantId() {
        return TENANT_ID.get();
    }

    public static UUID getBranchId() {
        return BRANCH_ID.get();
    }

    public static UUID getUserId() {
        return USER_ID.get();
    }

    public static UUID getDeviceId() {
        return DEVICE_ID.get();
    }

    public static void clear() {
        TENANT_ID.remove();
        BRANCH_ID.remove();
        USER_ID.remove();
        DEVICE_ID.remove();
    }
}
