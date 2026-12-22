package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.security.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** BO-02: branchId null means the role applies tenant-wide (only meaningful for OWNER). */
public record InviteUserRequest(
        @NotBlank @Email String email,
        @NotBlank String fullName,
        @NotBlank @Size(min = 8) String initialPassword,
        @NotNull Role role,
        UUID branchId) {
}
