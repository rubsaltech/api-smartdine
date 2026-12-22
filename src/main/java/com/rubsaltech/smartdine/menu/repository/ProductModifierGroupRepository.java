package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ProductModifierGroup;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductModifierGroupRepository extends JpaRepository<ProductModifierGroup, UUID> {
    List<ProductModifierGroup> findAllByProductIdOrderBySortOrder(UUID productId);

    List<ProductModifierGroup> findAllByModifierGroupId(UUID modifierGroupId);

    List<ProductModifierGroup> findAllByMenuVersionId(UUID menuVersionId);

    Optional<ProductModifierGroup> findByProductIdAndModifierGroupId(UUID productId, UUID modifierGroupId);
}
