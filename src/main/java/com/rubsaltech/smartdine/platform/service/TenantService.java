package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.platform.Tenant;
import com.rubsaltech.smartdine.platform.dto.TenantOnboardingRequest;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import com.rubsaltech.smartdine.security.Role;
import com.rubsaltech.smartdine.tenancy.TenantContext;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-01 + platform onboarding: tenant creation is a platform-admin action, not routine restaurant work. */
@Service
public class TenantService {

    private final TenantRepository tenantRepository;
    private final UserService userService;

    public TenantService(TenantRepository tenantRepository, UserService userService) {
        this.tenantRepository = tenantRepository;
        this.userService = userService;
    }

    /**
     * Runs with no TenantContext set (the platform admin caller has none), so the
     * Tenant row itself - which has no tenant_id of its own - saves fine. The
     * owner user, though, must land in the *new* tenant: {@link UserService#provisionUser}
     * stamps whatever TenantContext is current, so we point it at the freshly
     * created tenant for that one call, in a separate transaction/session from
     * the tenant insert (Hibernate's discriminator multitenancy validates that a
     * single session never sees two different tenant identifiers).
     */
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public Tenant onboard(TenantOnboardingRequest request) {
        Tenant tenant = new Tenant();
        tenant.setName(request.name());
        tenant.setLegalName(request.legalName());
        tenant.setTaxId(request.taxId());
        tenant = tenantRepository.save(tenant);

        TenantContext.set(tenant.getId(), null, null, null);
        try {
            userService.provisionUser(request.ownerEmail(), request.ownerFullName(),
                    request.ownerPassword(), Role.OWNER, null);
        } finally {
            TenantContext.clear();
        }

        return tenant;
    }

    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Transactional(readOnly = true)
    public List<Tenant> listAll() {
        return tenantRepository.findAll();
    }
}
