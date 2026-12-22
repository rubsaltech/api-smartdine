package com.rubsaltech.smartdine.platform.web;

import com.rubsaltech.smartdine.order.repository.DeliveryZoneRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.BranchStatus;
import com.rubsaltech.smartdine.platform.OnlineOrderingSettings;
import com.rubsaltech.smartdine.platform.dto.PublicBranchView;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import com.rubsaltech.smartdine.platform.service.BranchService;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Public (no login) branch list for the online ordering website. */
@RestController
public class PublicBranchController {

    private final BranchService branchService;
    private final DeliveryZoneRepository deliveryZoneRepository;
    private final TenantRepository tenantRepository;

    public PublicBranchController(BranchService branchService, DeliveryZoneRepository deliveryZoneRepository,
                                  TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
        this.branchService = branchService;
        this.deliveryZoneRepository = deliveryZoneRepository;
    }

    @GetMapping("/api/public/tenants/{tenantId}/branches")
    @Transactional(readOnly = true)
    public List<PublicBranchView> list(@PathVariable UUID tenantId) {
        if (!tenantRepository.isActive(tenantId)) {
            return List.of();   // suspended business: its website lists no branches
        }
        ZonedDateTime now = ZonedDateTime.now();
        return branchService.listForCurrentTenant(tenantId).stream().map(b -> toView(b, now)).toList();
    }

    private PublicBranchView toView(Branch b, ZonedDateTime now) {
        Map<String, Object> online = OnlineOrderingSettings.effective(b);
        Map<String, Object> today = OnlineOrderingSettings.todayHours(online, b.getTimezone(), now);
        boolean accepting = b.getStatus() == BranchStatus.OPEN
                && OnlineOrderingSettings.bool(online, "enabled")
                && OnlineOrderingSettings.isOpenAt(online, b.getTimezone(), now);
        String closedMessage = b.getStatus() == BranchStatus.PAUSED
                ? "Temporarily not taking orders - please try again shortly."
                : OnlineOrderingSettings.message(online, "closed", "We are currently closed for online orders.");
        List<PublicBranchView.Zone> zones = deliveryZoneRepository.findAllByBranchIdAndActiveTrue(b.getId()).stream()
                .map(z -> new PublicBranchView.Zone(z.getName(), z.getPostalCodes(), z.getFeeMinor(),
                        z.getMinimumOrderMinor(), z.getEtaMinutes()))
                .toList();
        return new PublicBranchView(
                b.getId(), b.getName(), b.getAddress(), b.getImageUrl(), b.getCurrency(), b.getTimezone(), b.getStatus(),
                accepting, accepting ? null : closedMessage,
                today == null ? null : new PublicBranchView.TodayHours(
                        (String) today.get("open"), (String) today.get("close"), (Boolean) today.get("closed")),
                OnlineOrderingSettings.bool(online, "pickupEnabled"),
                OnlineOrderingSettings.bool(online, "deliveryEnabled"),
                String.valueOf(online.getOrDefault("prepTime", "20-30")),
                OnlineOrderingSettings.number(online, "minimumOrderMinor"),
                zones);
    }
}
