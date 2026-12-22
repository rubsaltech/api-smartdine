package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.platform.DeviceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record DeviceRegisterRequest(
        @NotNull UUID branchId,
        @NotNull DeviceType deviceType,
        @NotBlank String name) {
}
