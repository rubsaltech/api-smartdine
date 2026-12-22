package com.rubsaltech.smartdine.order.service;

import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.order.DeliveryZone;
import com.rubsaltech.smartdine.order.dto.DeliveryZoneRequest;
import com.rubsaltech.smartdine.order.repository.DeliveryZoneRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-14: postal zones, fees, minimum value, delivery availability per branch. */
@Service
public class DeliveryZoneService {

    private final DeliveryZoneRepository deliveryZoneRepository;
    private final BranchRepository branchRepository;

    public DeliveryZoneService(DeliveryZoneRepository deliveryZoneRepository, BranchRepository branchRepository) {
        this.deliveryZoneRepository = deliveryZoneRepository;
        this.branchRepository = branchRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public DeliveryZone create(UUID branchId, DeliveryZoneRequest request) {
        Branch branch = branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"));
        DeliveryZone zone = new DeliveryZone();
        zone.setBranch(branch);
        apply(zone, request);
        return deliveryZoneRepository.save(zone);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public DeliveryZone update(UUID zoneId, DeliveryZoneRequest request) {
        DeliveryZone zone = deliveryZoneRepository.findById(zoneId)
                .orElseThrow(() -> new NotFoundException("Delivery zone not found"));
        apply(zone, request);
        return deliveryZoneRepository.save(zone);
    }

    private void apply(DeliveryZone zone, DeliveryZoneRequest request) {
        zone.setName(request.name());
        zone.setPostalCodes(request.postalCodes());
        zone.setFeeMinor(request.feeMinor());
        zone.setMinimumOrderMinor(request.minimumOrderMinor());
        zone.setEtaMinutes(request.etaMinutes());
        zone.setActive(request.active());
    }

    @Transactional(readOnly = true)
    public List<DeliveryZone> listForBranch(UUID branchId) {
        return deliveryZoneRepository.findAllByBranchId(branchId);
    }
}
