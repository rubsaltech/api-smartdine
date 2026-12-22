package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ModifierGroup;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModifierGroupRepository extends JpaRepository<ModifierGroup, UUID> {
    List<ModifierGroup> findAllByMenuVersionIdOrderBySortOrder(UUID menuVersionId);
}
