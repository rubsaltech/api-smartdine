package com.rubsaltech.smartdine.security;

import java.util.UUID;

public record AuthenticatedPrincipal(
        UUID userId,
        UUID tenantId,
        UUID branchId,
        Role role,
        UUID deviceId,
        String email) {
}
