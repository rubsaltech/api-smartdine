package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ForbiddenException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.BranchStatus;
import com.rubsaltech.smartdine.platform.OnlineOrderingSettings;
import com.rubsaltech.smartdine.platform.dto.BranchRequest;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.security.AuthenticatedPrincipal;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-01: branches within the current tenant; tenant isolation comes from the @TenantId filter. */
@Service
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Branch create(BranchRequest request) {
        Branch branch = new Branch();
        branch.setName(request.name());
        branch.setTimezone(request.timezone());
        branch.setCurrency(request.currency());
        branch.setAddress(request.address());
        branch.setImageUrl(blankToNull(request.imageUrl()));
        return branchRepository.save(branch);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Branch update(UUID branchId, BranchRequest request) {
        requireBranchScope(branchId);
        Branch branch = get(branchId);
        branch.setName(request.name().trim());
        branch.setTimezone(request.timezone());
        branch.setCurrency(request.currency().trim().toUpperCase(java.util.Locale.ROOT));
        branch.setAddress(blankToNull(request.address()));
        branch.setImageUrl(blankToNull(request.imageUrl()));
        return branchRepository.save(branch);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public Map<String, Object> onlineSettings(UUID branchId) {
        requireBranchScope(branchId);
        return OnlineOrderingSettings.effective(get(branchId));
    }

    /** BO-11: replaces the branch's online ordering settings (unknown keys are ignored). */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Map<String, Object> updateOnlineSettings(UUID branchId, Map<String, Object> settings) {
        requireBranchScope(branchId);
        Branch branch = get(branchId);
        Map<String, Object> stored = new HashMap<>(branch.getOnlineSettings());
        for (String key : OnlineOrderingSettings.defaults().keySet()) {
            if (settings.containsKey(key)) {
                stored.put(key, settings.get(key));
            }
        }
        if (OnlineOrderingSettings.number(stored, "minimumOrderMinor") < 0) {
            throw new BadRequestException("Minimum order cannot be negative");
        }
        branch.setOnlineSettings(stored);
        branchRepository.save(branch);
        return OnlineOrderingSettings.effective(branch);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    @Transactional(readOnly = true)
    public List<Branch> listForCurrentTenant(UUID tenantId) {
        return branchRepository.findAllByTenantId(tenantId);
    }

    @Transactional(readOnly = true)
    public Branch get(UUID branchId) {
        return branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Branch updateStatus(UUID branchId, BranchStatus status) {
        Branch branch = get(branchId);
        branch.setStatus(status);
        return branchRepository.save(branch);
    }

    public static void requireBranchScope(UUID branchId) {
        AuthenticatedPrincipal principal = CurrentUser.get();
        if (principal.branchId() != null && !principal.branchId().equals(branchId)) {
            throw new ForbiddenException("Not permitted for this branch");
        }
    }
}
