package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.security.Role;
import java.time.Instant;
import java.util.UUID;

public record LoginResponse(
        String accessToken,
        Instant expiresAt,
        UUID userId,
        UUID tenantId,
        UUID branchId,
        Role role,
        String fullName) {
}
