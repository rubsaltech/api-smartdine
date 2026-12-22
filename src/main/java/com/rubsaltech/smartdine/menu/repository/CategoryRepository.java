package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.Category;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findAllByMenuVersionIdOrderBySortOrder(UUID menuVersionId);
}
