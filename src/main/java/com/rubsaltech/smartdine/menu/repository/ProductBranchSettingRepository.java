package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ProductBranchSetting;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductBranchSettingRepository extends JpaRepository<ProductBranchSetting, UUID> {
    Optional<ProductBranchSetting> findByBranchIdAndProductId(UUID branchId, UUID productId);

    List<ProductBranchSetting> findAllByBranchIdAndProductIdIn(UUID branchId, List<UUID> productIds);

    List<ProductBranchSetting> findAllByProductId(UUID productId);
}
