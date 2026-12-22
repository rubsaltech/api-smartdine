package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.security.Role;
import java.time.Instant;
import java.util.UUID;

/** The new business's ids plus an Owner access token. branchId/branchName are null when no branch was requested. */
public record BusinessRegistrationResponse(
        UUID tenantId,
        String businessName,
        UUID branchId,
        String branchName,
        UUID userId,
        String fullName,
        Role role,
        String accessToken,
        Instant expiresAt) {
}
