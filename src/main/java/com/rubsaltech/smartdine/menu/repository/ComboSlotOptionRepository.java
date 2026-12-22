package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ComboSlotOption;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComboSlotOptionRepository extends JpaRepository<ComboSlotOption, UUID> {
    List<ComboSlotOption> findAllBySlotIdOrderBySortOrderAsc(UUID slotId);

    List<ComboSlotOption> findAllByProductId(UUID productId);

    @Query("select o from ComboSlotOption o where o.slot.comboProduct.id = :comboId order by o.slot.sortOrder, o.sortOrder")
    List<ComboSlotOption> findAllForCombo(@Param("comboId") UUID comboId);
}
