package com.rubsaltech.smartdine.platform.dto;

import java.time.Instant;
import java.util.UUID;

public record DeviceLoginResponse(
        String accessToken,
        Instant expiresAt,
        UUID deviceId,
        UUID tenantId,
        UUID branchId) {
}
