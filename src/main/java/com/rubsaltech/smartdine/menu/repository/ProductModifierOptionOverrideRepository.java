package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ProductModifierOptionOverride;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductModifierOptionOverrideRepository extends JpaRepository<ProductModifierOptionOverride, UUID> {
    List<ProductModifierOptionOverride> findAllByProductModifierGroupId(UUID productModifierGroupId);

    List<ProductModifierOptionOverride> findAllByModifierOptionId(UUID modifierOptionId);
}
