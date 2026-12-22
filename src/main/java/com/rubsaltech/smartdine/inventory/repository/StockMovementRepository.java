package com.rubsaltech.smartdine.inventory.repository;

import com.rubsaltech.smartdine.inventory.StockMovement;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Quantities are stored signed (stock in > 0, stock out < 0), so current stock is a plain sum. */
public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    @Query("select m.ingredient.id, sum(m.quantity) from StockMovement m where m.branch.id = :branchId group by m.ingredient.id")
    List<Object[]> sumByIngredientForBranch(@Param("branchId") UUID branchId);

    @Query("select m.ingredient.id, sum(m.quantity) from StockMovement m group by m.ingredient.id")
    List<Object[]> sumByIngredient();

    List<StockMovement> findAllByBranchIdOrderByCreatedAtDesc(UUID branchId, Pageable pageable);

    List<StockMovement> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
