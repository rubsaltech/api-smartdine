package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.platform.Tenant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;

/**
 * Back Office "Configuration" + "Restaurant Branding": the business's own details plus a
 * free-form settings map (general, taxes, payments, workflow, notifications, branding,
 * public website, content, SEO and social).
 */
public record TenantSettingsDto(
        UUID id,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 200) String legalName,
        @Size(max = 50) String taxId,
        String subscriptionPlan,
        Map<String, Object> settings) {

    public static TenantSettingsDto from(Tenant t) {
        return new TenantSettingsDto(t.getId(), t.getName(), t.getLegalName(), t.getTaxId(),
                t.getSubscriptionPlan(), t.getSettings());
    }
}
