package com.rubsaltech.smartdine.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Devices authenticate with the id/secret pair issued when they were registered (BO-06). */
public record DeviceLoginRequest(@NotNull UUID deviceId, @NotBlank String secret) {
}
