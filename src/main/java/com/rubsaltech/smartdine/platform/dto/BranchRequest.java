package com.rubsaltech.smartdine.platform.dto;

import jakarta.validation.constraints.NotBlank;

public record BranchRequest(
        @NotBlank String name,
        @NotBlank String timezone,
        @NotBlank String currency,
        String address,
        String imageUrl) {
}
