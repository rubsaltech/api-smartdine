package com.rubsaltech.smartdine.platform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Public self-service sign-up: creates the business (tenant) and its Owner account.
 * Only owner name, email and password are required. businessName defaults to the owner's
 * name; a first branch is created only if branchName is given (otherwise the Owner sets
 * it up after logging in via POST /api/branches). The email must first be verified with the code
 * sent by POST /auth/register/send-code.
 */
public record BusinessRegistrationRequest(
        @Size(max = 200) String businessName,
        @Size(max = 200) String legalName,
        @Size(max = 50) String taxId,
        @NotBlank @Size(max = 200) String ownerFullName,
        @NotBlank @Email String ownerEmail,
        @NotBlank @Size(min = 8, max = 100) String ownerPassword,
        @Size(max = 200) String branchName,
        @Size(max = 500) String branchAddress,
        @Size(max = 64) String timezone,
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "must be a 3-letter ISO currency code") String currency,
        /** The 6-digit code emailed by POST /auth/register/send-code: proves the owner's email. */
        @Size(max = 12) String emailCode) {
}
