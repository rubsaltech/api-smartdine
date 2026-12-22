package com.rubsaltech.smartdine.pos.repository;

import com.rubsaltech.smartdine.pos.Shift;
import com.rubsaltech.smartdine.pos.ShiftStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRepository extends JpaRepository<Shift, UUID> {
    Optional<Shift> findByRegisterDeviceIdAndStatus(UUID registerDeviceId, ShiftStatus status);

    List<Shift> findAllByBranchId(UUID branchId);

    Optional<Shift> findFirstByBranchIdAndOpenedByIdAndStatusOrderByOpenedAtDesc(UUID branchId, UUID openedById,
                                                                                ShiftStatus status);
}
