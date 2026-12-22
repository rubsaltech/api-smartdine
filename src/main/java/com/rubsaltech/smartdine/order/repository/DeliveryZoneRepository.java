package com.rubsaltech.smartdine.order.repository;

import com.rubsaltech.smartdine.order.DeliveryZone;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryZoneRepository extends JpaRepository<DeliveryZone, UUID> {
    List<DeliveryZone> findAllByBranchIdAndActiveTrue(UUID branchId);

    List<DeliveryZone> findAllByBranchId(UUID branchId);
}
