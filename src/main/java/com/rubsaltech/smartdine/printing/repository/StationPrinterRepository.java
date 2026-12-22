package com.rubsaltech.smartdine.printing.repository;

import com.rubsaltech.smartdine.printing.StationPrinter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StationPrinterRepository extends JpaRepository<StationPrinter, UUID> {
    List<StationPrinter> findAllByBranchIdOrderByStationAsc(UUID branchId);

    List<StationPrinter> findAllByOrderByStationAsc();

    Optional<StationPrinter> findByBranchIdAndStation(UUID branchId, String station);

    Optional<StationPrinter> findByBranchIdAndCatchAllTrue(UUID branchId);
}
