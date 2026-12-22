package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.platform.Tenant;
import com.rubsaltech.smartdine.platform.TenantStatus;
import java.util.UUID;

public record TenantResponse(UUID id, String name, String legalName, String taxId,
                              TenantStatus status, String subscriptionPlan) {
    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(tenant.getId(), tenant.getName(), tenant.getLegalName(),
                tenant.getTaxId(), tenant.getStatus(), tenant.getSubscriptionPlan());
    }
}
