package com.rubsaltech.smartdine.platform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** BO-01/Platform: a platform admin onboards a new tenant and its first Owner in one step. */
public record TenantOnboardingRequest(
        @NotBlank String name,
        String legalName,
        String taxId,
        @NotBlank @Email String ownerEmail,
        @NotBlank String ownerFullName,
        @NotBlank @Size(min = 8) String ownerPassword) {
}
