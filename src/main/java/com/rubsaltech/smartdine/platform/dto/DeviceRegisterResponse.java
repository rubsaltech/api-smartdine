package com.rubsaltech.smartdine.platform.dto;

import java.util.UUID;

/** secret is returned exactly once - only its hash is stored. */
public record DeviceRegisterResponse(UUID deviceId, String secret) {
}
