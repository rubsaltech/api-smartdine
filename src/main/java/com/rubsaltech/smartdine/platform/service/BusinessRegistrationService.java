package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.Tenant;
import com.rubsaltech.smartdine.platform.dto.BusinessRegistrationRequest;
import com.rubsaltech.smartdine.platform.dto.BusinessRegistrationResponse;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import com.rubsaltech.smartdine.security.JwtService;
import com.rubsaltech.smartdine.security.Role;
import com.rubsaltech.smartdine.tenancy.TenantContext;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Public self-service business registration: tenant + Owner (+ optional first branch).
 *
 * <p>Two transactions, like {@link TenantService#onboard}: Hibernate's discriminator
 * multitenancy fixes the tenant identifier when a session opens, so the tenant row is
 * inserted under the root context and the tenant-scoped rows (branch, owner, role) in a
 * second transaction opened after {@link TenantContext} points at the new tenant. That
 * second step is atomic; if it fails, the tenant row is deleted again so no orphan is left.
 */
@Service
public class BusinessRegistrationService {

    private static final String DEFAULT_TIMEZONE = "Europe/Madrid";
    private static final String DEFAULT_CURRENCY = "EUR";

    private final TenantRepository tenantRepository;
    private final BranchRepository branchRepository;
    private final AppUserRepository appUserRepository;
    private final UserService userService;
    private final JwtService jwtService;
    private final TransactionTemplate transactionTemplate;
    private final AccountEmailService accountEmailService;

    public BusinessRegistrationService(TenantRepository tenantRepository,
                                       BranchRepository branchRepository,
                                       AppUserRepository appUserRepository,
                                       UserService userService,
                                       JwtService jwtService,
                                       PlatformTransactionManager transactionManager,
                                       AccountEmailService accountEmailService) {
        this.tenantRepository = tenantRepository;
        this.branchRepository = branchRepository;
        this.appUserRepository = appUserRepository;
        this.userService = userService;
        this.jwtService = jwtService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.accountEmailService = accountEmailService;
    }

    public BusinessRegistrationResponse register(BusinessRegistrationRequest request) {
        String email = request.ownerEmail().trim();
        String timezone = resolveTimezone(request.timezone());
        String currency = isBlank(request.currency())
                ? DEFAULT_CURRENCY : request.currency().trim().toUpperCase(Locale.ROOT);
        String branchName = trimToNull(request.branchName()); // null = no branch yet, set up after login
        String ownerFullName = request.ownerFullName().trim();
        String businessName = isBlank(request.businessName()) ? ownerFullName : request.businessName().trim();

        // Checked up front (root context = cross-tenant lookup) so a taken email never creates a tenant.
        if (appUserRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new BadRequestException("A user with this email already exists");
        }
        // The owner proves the email is theirs with the code we sent to it.
        accountEmailService.verifyRegistrationCode(email, request.emailCode());

        TenantContext.clear();
        Tenant tenant = new Tenant();
        tenant.setName(businessName);
        tenant.setLegalName(trimToNull(request.legalName()));
        tenant.setTaxId(trimToNull(request.taxId()));
        Tenant savedTenant = tenantRepository.save(tenant);

        Branch branch;
        AppUser owner;
        TenantContext.set(savedTenant.getId(), null, null, null);
        try {
            Object[] created = transactionTemplate.execute(status -> {
                Branch b = null;
                if (branchName != null) {
                    b = new Branch();
                    b.setName(branchName);
                    b.setTimezone(timezone);
                    b.setCurrency(currency);
                    b.setAddress(trimToNull(request.branchAddress()));
                    b = branchRepository.save(b);
                }

                // Tenant-wide Owner (branchId null), same as platform-admin onboarding.
                AppUser u = userService.provisionUser(email, ownerFullName,
                        request.ownerPassword(), Role.OWNER, null);
                return new Object[] {b, u};
            });
            branch = (Branch) created[0];
            owner = (AppUser) created[1];
        } catch (RuntimeException e) {
            TenantContext.clear();
            tenantRepository.deleteById(savedTenant.getId());
            throw e;
        } finally {
            TenantContext.clear();
        }

        String token = jwtService.issueUserToken(owner.getId(), savedTenant.getId(), null, Role.OWNER,
                owner.getEmail());

        return new BusinessRegistrationResponse(savedTenant.getId(), savedTenant.getName(),
                branch != null ? branch.getId() : null, branch != null ? branch.getName() : null, owner.getId(), owner.getFullName(), Role.OWNER,
                token, jwtService.expiryFromNow());
    }

    private static String resolveTimezone(String timezone) {
        if (isBlank(timezone)) {
            return DEFAULT_TIMEZONE;
        }
        try {
            return ZoneId.of(timezone.trim()).getId();
        } catch (DateTimeException e) {
            throw new BadRequestException("Unknown timezone: " + timezone);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String trimToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
