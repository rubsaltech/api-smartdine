package com.rubsaltech.smartdine.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey key;
    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String issueUserToken(UUID userId, UUID tenantId, UUID branchId, Role role, String email) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("typ", "USER")
                .claim("tenantId", tenantId.toString())
                .claim("role", role.name())
                .claim("email", email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofMinutes(properties.accessTokenTtlMinutes()))));
        if (branchId != null) {
            builder.claim("branchId", branchId.toString());
        }
        return builder.signWith(key).compact();
    }

    public String issueDeviceToken(UUID deviceId, UUID tenantId, UUID branchId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(deviceId.toString())
                .claim("typ", "DEVICE")
                .claim("tenantId", tenantId.toString())
                .claim("branchId", branchId.toString())
                .claim("role", Role.DEVICE.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofMinutes(properties.accessTokenTtlMinutes()))))
                .signWith(key)
                .compact();
    }

    public Instant expiryFromNow() {
        return Instant.now().plus(Duration.ofMinutes(properties.accessTokenTtlMinutes()));
    }

    public Optional<AuthenticatedPrincipal> parse(String token) {
        try {
            var claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token)
                    .getPayload();

            UUID subject = UUID.fromString(claims.getSubject());
            UUID tenantId = UUID.fromString(claims.get("tenantId", String.class));
            Role role = Role.valueOf(claims.get("role", String.class));
            String branchIdClaim = claims.get("branchId", String.class);
            UUID branchId = branchIdClaim != null ? UUID.fromString(branchIdClaim) : null;
            String typ = claims.get("typ", String.class);

            if ("DEVICE".equals(typ)) {
                return Optional.of(new AuthenticatedPrincipal(null, tenantId, branchId, role, subject, null));
            }
            String email = claims.get("email", String.class);
            return Optional.of(new AuthenticatedPrincipal(subject, tenantId, branchId, role, null, email));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
