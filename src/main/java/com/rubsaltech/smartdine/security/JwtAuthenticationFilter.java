package com.rubsaltech.smartdine.security;

import com.rubsaltech.smartdine.platform.AppUserStatus;
import com.rubsaltech.smartdine.platform.DeviceStatus;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.repository.DeviceRepository;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import com.rubsaltech.smartdine.tenancy.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Validates the bearer JWT and - critically - populates {@link TenantContext}
 * for the duration of the request, which is what drives Hibernate's
 * {@code @TenantId} filtering. Always cleared in {@code finally}, since
 * threads are pooled and reused across requests.
 *
 * <p>Also re-checks the user/device's current status on every request (not
 * just at login) so a revoked account or device loses access immediately,
 * per BO-02/BO-06 - not only once its token happens to expire.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AppUserRepository appUserRepository;
    private final DeviceRepository deviceRepository;
    private final TenantRepository tenantRepository;

    public JwtAuthenticationFilter(JwtService jwtService, AppUserRepository appUserRepository,
                                    DeviceRepository deviceRepository, TenantRepository tenantRepository) {
        this.jwtService = jwtService;
        this.appUserRepository = appUserRepository;
        this.deviceRepository = deviceRepository;
        this.tenantRepository = tenantRepository;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {
        try {
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                String token = header.substring(7);
                Optional<AuthenticatedPrincipal> principal = jwtService.parse(token);
                if (principal.isPresent() && isCurrentlyActive(principal.get())) {
                    AuthenticatedPrincipal p = principal.get();
                    TenantContext.set(p.tenantId(), p.branchId(), p.userId(), p.deviceId());

                    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + p.role().name()));
                    var authentication = new UsernamePasswordAuthenticationToken(p, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private boolean isCurrentlyActive(AuthenticatedPrincipal p) {
        // a business suspended from the SmartDine console loses access at once, not at token expiry
        if (p.tenantId() != null && !tenantRepository.isActive(p.tenantId())) {
            return false;
        }
        if (p.deviceId() != null) {
            return deviceRepository.findById(p.deviceId())
                    .map(d -> d.getStatus() == DeviceStatus.ACTIVE)
                    .orElse(false);
        }
        return appUserRepository.findById(p.userId())
                .map(u -> u.getStatus() == AppUserStatus.ACTIVE)
                .orElse(false);
    }
}
