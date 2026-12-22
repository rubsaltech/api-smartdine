package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 6-digit email codes for sign-up and password reset. A code lasts 10 minutes, allows 5 wrong
 * tries, and a new one can be requested once a minute (which replaces the old one).
 */
@Service
public class EmailCodeService {

    public enum Purpose { REGISTER, RESET_PASSWORD }

    static final Duration VALIDITY = Duration.ofMinutes(10);
    static final Duration RESEND_AFTER = Duration.ofSeconds(60);
    static final int MAX_ATTEMPTS = 5;

    private final JdbcTemplate jdbc;
    private final SecureRandom random = new SecureRandom();

    public EmailCodeService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Creates a new code for this email and purpose and returns it (to be emailed). */
    @Transactional
    public String issue(String email, Purpose purpose) {
        String key = normalize(email);
        List<Timestamp> last = jdbc.queryForList(
                "select created_at from email_code where lower(email) = ? and purpose = ? order by created_at desc limit 1",
                Timestamp.class, key, purpose.name());
        if (!last.isEmpty() && last.get(0).toInstant().isAfter(Instant.now().minus(RESEND_AFTER))) {
            throw new BadRequestException("A code was just sent. Please wait a minute before asking for a new one.");
        }
        // Only the newest code counts.
        jdbc.update("update email_code set used_at = now() where lower(email) = ? and purpose = ? and used_at is null",
                key, purpose.name());
        String code = String.format("%06d", random.nextInt(1_000_000));
        jdbc.update("insert into email_code (id, email, purpose, code_hash, expires_at) values (?, ?, ?, ?, ?)",
                UUID.randomUUID(), key, purpose.name(), hash(key, code), Timestamp.from(Instant.now().plus(VALIDITY)));
        return code;
    }

    /** Checks the code and uses it up; throws a readable error when it is wrong, used or expired. */
    @Transactional(noRollbackFor = BadRequestException.class)
    public void consume(String email, Purpose purpose, String code) {
        String key = normalize(email);
        List<java.util.Map<String, Object>> rows = jdbc.queryForList(
                "select id, code_hash, attempts, expires_at from email_code "
                        + "where lower(email) = ? and purpose = ? and used_at is null order by created_at desc limit 1 for update",
                key, purpose.name());
        if (rows.isEmpty()) {
            throw new BadRequestException("No valid code for this email. Please request a new code.");
        }
        var row = rows.get(0);
        UUID id = (UUID) row.get("id");
        int attempts = ((Number) row.get("attempts")).intValue();
        Instant expiresAt = ((Timestamp) row.get("expires_at")).toInstant();
        if (expiresAt.isBefore(Instant.now())) {
            throw new BadRequestException("This code has expired. Please request a new code.");
        }
        if (attempts >= MAX_ATTEMPTS) {
            throw new BadRequestException("Too many wrong codes. Please request a new code.");
        }
        String given = code == null ? "" : code.replaceAll("\\s", "");
        if (!MessageDigest.isEqual(hash(key, given).getBytes(StandardCharsets.UTF_8),
                ((String) row.get("code_hash")).getBytes(StandardCharsets.UTF_8))) {
            jdbc.update("update email_code set attempts = attempts + 1 where id = ?", id);
            int left = MAX_ATTEMPTS - attempts - 1;
            throw new BadRequestException(left > 0
                    ? "Wrong code. " + left + (left == 1 ? " try" : " tries") + " left."
                    : "Too many wrong codes. Please request a new code.");
        }
        jdbc.update("update email_code set used_at = now() where id = ?", id);
    }

    static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String hash(String email, String code) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest((email + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
