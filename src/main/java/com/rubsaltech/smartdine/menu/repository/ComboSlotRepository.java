package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ComboSlot;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComboSlotRepository extends JpaRepository<ComboSlot, UUID> {
    List<ComboSlot> findAllByComboProductIdOrderBySortOrderAsc(UUID comboProductId);

    List<ComboSlot> findAllByMenuVersionId(UUID menuVersionId);
}
