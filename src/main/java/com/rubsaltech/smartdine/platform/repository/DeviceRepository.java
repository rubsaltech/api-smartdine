package com.rubsaltech.smartdine.platform.repository;

import com.rubsaltech.smartdine.platform.Device;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, UUID> {
    List<Device> findAllByBranchId(UUID branchId);
}
