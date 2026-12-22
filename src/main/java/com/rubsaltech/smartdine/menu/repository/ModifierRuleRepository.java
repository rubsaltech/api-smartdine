package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.ModifierRule;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModifierRuleRepository extends JpaRepository<ModifierRule, UUID> {
    List<ModifierRule> findAllByMenuVersionId(UUID menuVersionId);

    List<ModifierRule> findAllByProductId(UUID productId);

    /** Rules touching any of these options, from either side. */
    @Query("select r from ModifierRule r where r.option.id in :optionIds or r.targetOption.id in :optionIds")
    List<ModifierRule> findAllTouchingOptions(@Param("optionIds") java.util.Collection<UUID> optionIds);
}
