package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.AppUserStatus;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.service.EmailCodeService.Purpose;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sign-up email verification and "forgot password", both with a 6-digit code sent by email. */
@Service
public class AccountEmailService {

    private final EmailCodeService codes;
    private final EmailSender emailSender;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    public AccountEmailService(EmailCodeService codes, EmailSender emailSender, AppUserRepository appUserRepository,
                               PasswordEncoder passwordEncoder, JdbcTemplate jdbc) {
        this.codes = codes;
        this.emailSender = emailSender;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
    }

    /** Step 1 of sign-up: email a code to prove the address is the user's. */
    public void sendRegistrationCode(String email) {
        if (appUserRepository.findByEmailIgnoreCase(email.trim()).isPresent()) {
            throw new BadRequestException("A user with this email already exists");
        }
        String code = codes.issue(email, Purpose.REGISTER);
        emailSender.send(email.trim(), EmailTemplates.verification(code));
    }

    /** Checked by the sign-up itself, right before the account is created. */
    public void verifyRegistrationCode(String email, String code) {
        if (code == null || code.isBlank()) {
            throw new BadRequestException("Enter the 6-digit code we emailed you");
        }
        codes.consume(email, Purpose.REGISTER, code);
    }

    /**
     * "Forgot password": emails a code when an active account has this email. For an unknown email
     * nothing is sent, and the answer is the same, so the screen does not reveal who has an account.
     */
    public void sendPasswordResetCode(String email) {
        Optional<AppUser> user = appUserRepository.findByEmailIgnoreCase(email.trim());
        if (user.isEmpty() || user.get().getStatus() != AppUserStatus.ACTIVE) {
            return;
        }
        String code = codes.issue(email, Purpose.RESET_PASSWORD);
        emailSender.send(user.get().getEmail(), EmailTemplates.passwordReset(user.get().getFullName(), code));
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void resetPassword(String email, String code, String newPassword) {
        Optional<AppUser> user = appUserRepository.findByEmailIgnoreCase(email.trim());
        if (user.isEmpty() || user.get().getStatus() != AppUserStatus.ACTIVE) {
            throw new BadRequestException("No valid code for this email. Please request a new code.");
        }
        codes.consume(email, Purpose.RESET_PASSWORD, code);
        // Plain SQL: the account belongs to a business, and nobody is logged in here.
        jdbc.update("update app_user set password_hash = ?, updated_at = now() where id = ?",
                passwordEncoder.encode(newPassword), user.get().getId());
    }
}
