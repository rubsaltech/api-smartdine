package com.rubsaltech.smartdine.tenancy;

import static org.assertj.core.api.Assertions.assertThat;

import com.rubsaltech.smartdine.AbstractIntegrationTest;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.Tenant;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Exercises the Hibernate {@code @TenantId} wiring directly (see
 * TenantScopedEntity / TenantIdentifierResolver): a query made under one
 * tenant's context must never surface another tenant's rows, satisfying the
 * SRS's "verify tenant isolation with negative tests" requirement. Requires
 * Docker (see AbstractIntegrationTest).
 */
class TenantIsolationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private BranchRepository branchRepository;

    /** A business needs a name (tenant.name is NOT NULL). */
    private static Tenant tenant(String name) {
        Tenant t = new Tenant();
        t.setName("Isolation test " + name);
        return t;
    }

    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void aTenantsQueryNeverReturnsAnotherTenantsBranch() {
        Tenant tenantA = tenantRepository.save(tenant("A"));
        Tenant tenantB = tenantRepository.save(tenant("B"));

        TenantContext.set(tenantA.getId(), null, null, null);
        Branch branchA = new Branch();
        branchA.setName("Branch A");
        branchRepository.save(branchA);

        TenantContext.set(tenantB.getId(), null, null, null);
        Branch branchB = new Branch();
        branchB.setName("Branch B");
        branchRepository.save(branchB);

        TenantContext.set(tenantA.getId(), null, null, null);
        assertThat(branchRepository.findAll())
                .extracting(Branch::getName)
                .containsExactly("Branch A");

        TenantContext.set(tenantB.getId(), null, null, null);
        assertThat(branchRepository.findAll())
                .extracting(Branch::getName)
                .containsExactly("Branch B");
    }

    @Test
    void rootContextSeesAcrossAllTenants() {
        Tenant tenantA = tenantRepository.save(tenant("Root A"));
        Tenant tenantB = tenantRepository.save(tenant("Root B"));

        TenantContext.set(tenantA.getId(), null, null, null);
        Branch branchA = new Branch();
        branchA.setName("Root Visible A");
        branchRepository.save(branchA);

        TenantContext.set(tenantB.getId(), null, null, null);
        Branch branchB = new Branch();
        branchB.setName("Root Visible B");
        branchRepository.save(branchB);

        TenantContext.clear();
        assertThat(branchRepository.findAll())
                .extracting(Branch::getName)
                .contains("Root Visible A", "Root Visible B");
    }
}
