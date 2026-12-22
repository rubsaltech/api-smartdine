package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.platform.Tenant;
import com.rubsaltech.smartdine.platform.dto.TenantSettingsDto;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The signed-in user's own business settings, and the public subset used for branding. */
@Service
public class TenantSettingsService {

    /** Settings are stored inline (including an uploaded logo as a data URL), so cap their size. */
    private static final int MAX_SETTINGS_JSON_CHARS = 1_500_000;

    /** Keys safe to expose without authentication (storefront branding and SEO). */
    private static final List<String> PUBLIC_KEYS = List.of(
            "logo", "primaryColor", "secondaryColor", "tagline", "publicSite", "content", "seo", "social");

    private final TenantRepository tenantRepository;

    public TenantSettingsService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public Tenant current() {
        UUID tenantId = CurrentUser.get().tenantId();
        return tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Business not found"));
    }

    @PreAuthorize("hasRole('OWNER')")
    @Transactional
    public Tenant update(TenantSettingsDto request) {
        Tenant tenant = tenantRepository.findById(CurrentUser.get().tenantId())
                .orElseThrow(() -> new NotFoundException("Business not found"));
        tenant.setName(request.name().trim());
        tenant.setLegalName(blankToNull(request.legalName()));
        tenant.setTaxId(blankToNull(request.taxId()));
        if (request.settings() != null) {
            Map<String, Object> merged = new HashMap<>(tenant.getSettings());
            merged.putAll(request.settings());
            ensureSize(merged);
            tenant.setSettings(merged);
        }
        return tenantRepository.save(tenant);
    }

    /** Storefront branding for a tenant - no auth, so only whitelisted keys are returned. */
    @Transactional(readOnly = true)
    public Map<String, Object> publicBranding(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Business not found"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", tenant.getName());
        for (String key : PUBLIC_KEYS) {
            if (tenant.getSettings().containsKey(key)) {
                out.put(key, tenant.getSettings().get(key));
            }
        }
        return out;
    }

    private void ensureSize(Map<String, Object> settings) {
        if (approximateSize(settings) > MAX_SETTINGS_JSON_CHARS) {
            throw new BadRequestException("Settings are too large - use a smaller logo image (max ~1 MB)");
        }
    }

    /** Rough JSON size: total characters of all keys and scalar values, recursively. */
    private static long approximateSize(Object value) {
        if (value instanceof Map<?, ?> map) {
            long total = 2;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                total += String.valueOf(e.getKey()).length() + 4 + approximateSize(e.getValue());
            }
            return total;
        }
        if (value instanceof Iterable<?> items) {
            long total = 2;
            for (Object item : items) {
                total += 1 + approximateSize(item);
            }
            return total;
        }
        return value == null ? 4 : String.valueOf(value).length() + 2;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
