package com.rubsaltech.smartdine.pos.repository;

import com.rubsaltech.smartdine.pos.RestaurantTable;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, UUID> {
    List<RestaurantTable> findAllByBranchId(UUID branchId);

    List<RestaurantTable> findAllByBranchIdAndActiveTrueOrderBySortOrderAscNameAsc(UUID branchId);

    List<RestaurantTable> findAllByAreaIdAndActiveTrue(UUID areaId);
}
