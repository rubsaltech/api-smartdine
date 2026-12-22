package com.rubsaltech.smartdine.platform.web;

import com.rubsaltech.smartdine.platform.dto.TenantSettingsDto;
import com.rubsaltech.smartdine.platform.service.TenantSettingsService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TenantSettingsController {

    private final TenantSettingsService tenantSettingsService;

    public TenantSettingsController(TenantSettingsService tenantSettingsService) {
        this.tenantSettingsService = tenantSettingsService;
    }

    @GetMapping("/api/tenant/settings")
    public TenantSettingsDto get() {
        return TenantSettingsDto.from(tenantSettingsService.current());
    }

    @PutMapping("/api/tenant/settings")
    public TenantSettingsDto update(@Valid @RequestBody TenantSettingsDto request) {
        return TenantSettingsDto.from(tenantSettingsService.update(request));
    }

    /** Public storefront branding (logo, colours, tagline, site content, SEO). */
    @GetMapping("/api/public/tenants/{tenantId}/branding")
    public Map<String, Object> publicBranding(@PathVariable UUID tenantId) {
        return tenantSettingsService.publicBranding(tenantId);
    }
}
