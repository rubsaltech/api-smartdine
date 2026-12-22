package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ModifierOption;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModifierOptionRepository extends JpaRepository<ModifierOption, UUID> {
    List<ModifierOption> findAllByModifierGroupIdOrderBySortOrder(UUID modifierGroupId);
}
