package com.rubsaltech.smartdine.pos.repository;

import com.rubsaltech.smartdine.pos.ShiftCashMovement;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftCashMovementRepository extends JpaRepository<ShiftCashMovement, UUID> {
    List<ShiftCashMovement> findAllByShiftIdOrderByCreatedAtAsc(UUID shiftId);
}
