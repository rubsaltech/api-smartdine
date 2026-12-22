package com.rubsaltech.smartdine.platform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Public sign-up / password-reset requests that work with an emailed 6-digit code. */
public final class EmailCodeRequests {

    private EmailCodeRequests() {
    }

    /** Ask for a code: sign-up verification or "forgot password". */
    public record SendCode(@NotBlank @Email @Size(max = 320) String email) {
    }

    /** Set a new password with the code from the "forgot password" email. */
    public record ResetPassword(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(max = 12) String code,
            @NotBlank @Size(min = 8, max = 100) String newPassword) {
    }
}
