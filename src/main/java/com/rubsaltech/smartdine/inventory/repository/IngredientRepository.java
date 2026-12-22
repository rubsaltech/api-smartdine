package com.rubsaltech.smartdine.inventory.repository;

import com.rubsaltech.smartdine.inventory.Ingredient;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngredientRepository extends JpaRepository<Ingredient, UUID> {
}
