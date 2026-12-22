package com.rubsaltech.smartdine.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            new JwtProperties("test-only-secret-key-at-least-32-bytes-long", 60));

    @Test
    void userTokenRoundTripsItsClaims() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();

        String token = jwtService.issueUserToken(userId, tenantId, branchId, Role.MANAGER, "manager@example.com");
        Optional<AuthenticatedPrincipal> parsed = jwtService.parse(token);

        assertThat(parsed).isPresent();
        AuthenticatedPrincipal principal = parsed.get();
        assertThat(principal.userId()).isEqualTo(userId);
        assertThat(principal.tenantId()).isEqualTo(tenantId);
        assertThat(principal.branchId()).isEqualTo(branchId);
        assertThat(principal.role()).isEqualTo(Role.MANAGER);
        assertThat(principal.email()).isEqualTo("manager@example.com");
        assertThat(principal.deviceId()).isNull();
    }

    @Test
    void deviceTokenCarriesNoUserIdentity() {
        UUID deviceId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();

        String token = jwtService.issueDeviceToken(deviceId, tenantId, branchId);
        AuthenticatedPrincipal principal = jwtService.parse(token).orElseThrow();

        assertThat(principal.deviceId()).isEqualTo(deviceId);
        assertThat(principal.userId()).isNull();
        assertThat(principal.role()).isEqualTo(Role.DEVICE);
    }

    @Test
    void tokenSignedWithADifferentSecretIsRejected() {
        JwtService otherService = new JwtService(new JwtProperties("a-completely-different-32-byte-secret-key", 60));
        String token = otherService.issueUserToken(UUID.randomUUID(), UUID.randomUUID(), null, Role.OWNER, "a@b.com");

        assertThat(jwtService.parse(token)).isEmpty();
    }
}
