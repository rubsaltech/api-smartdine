package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.Product;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    /** Station codes used by menu items of the current business. */
    @org.springframework.data.jpa.repository.Query("select distinct p.defaultStation from Product p")
    List<String> findDistinctStations();

    List<Product> findAllByMenuVersionIdOrderBySortOrder(UUID menuVersionId);

    List<Product> findAllByCategoryIdOrderBySortOrder(UUID categoryId);
}
