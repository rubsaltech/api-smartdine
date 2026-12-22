package com.rubsaltech.smartdine.platform;

import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Replaces the seeded platform-admin password ("ChangeMe123!", migration V3) with the one given in
 * PLATFORM_ADMIN_PASSWORD at startup. The prod profile requires it, so a server never runs with the
 * well-known default.
 */
@Component
public class PlatformAdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PlatformAdminBootstrap.class);
    static final UUID PLATFORM_ADMIN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final String password;

    public PlatformAdminBootstrap(AppUserRepository users, PasswordEncoder encoder,
                                  @Value("${app.platform-admin.password:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (password == null || password.isBlank()) {
            return;
        }
        if (password.length() < 12) {
            throw new IllegalStateException("PLATFORM_ADMIN_PASSWORD must be at least 12 characters");
        }
        users.findById(PLATFORM_ADMIN_ID).ifPresent(admin -> {
            if (admin.getPasswordHash() == null || !encoder.matches(password, admin.getPasswordHash())) {
                admin.setPasswordHash(encoder.encode(password));
                users.save(admin);
                log.info("Platform admin password set from PLATFORM_ADMIN_PASSWORD");
            }
        });
    }
}
