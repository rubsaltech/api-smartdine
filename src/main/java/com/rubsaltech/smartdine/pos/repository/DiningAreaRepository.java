package com.rubsaltech.smartdine.pos.repository;

import com.rubsaltech.smartdine.pos.DiningArea;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiningAreaRepository extends JpaRepository<DiningArea, UUID> {
    List<DiningArea> findAllByBranchIdOrderBySortOrderAscNameAsc(UUID branchId);
}
