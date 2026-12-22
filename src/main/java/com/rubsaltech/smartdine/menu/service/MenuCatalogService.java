package com.rubsaltech.smartdine.menu.service;

import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.Category;
import com.rubsaltech.smartdine.menu.MenuVersion;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.dto.CategoryRequest;
import com.rubsaltech.smartdine.menu.dto.ProductRequest;
import com.rubsaltech.smartdine.menu.repository.CategoryRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-03/BO-04: categories, products, products - always edited against the current draft. */
@Service
public class MenuCatalogService {

    private final MenuVersionService menuVersionService;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public MenuCatalogService(MenuVersionService menuVersionService, CategoryRepository categoryRepository,
                               ProductRepository productRepository) {
        this.menuVersionService = menuVersionService;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Category createCategory(UUID tenantId, CategoryRequest request) {
        MenuVersion draft = menuVersionService.getOrCreateDraft(tenantId);
        Category category = new Category();
        category.setMenuVersion(draft);
        category.setName(request.name());
        category.setTranslations(request.translations() != null ? new HashMap<>(request.translations()) : new HashMap<>());
        category.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 0);
        return categoryRepository.save(category);
    }

    // Not readOnly: the first read after a publish creates (and must persist) the new draft.
    @Transactional
    public List<Category> listDraftCategories(UUID tenantId) {
        MenuVersion draft = menuVersionService.getOrCreateDraft(tenantId);
        return categoryRepository.findAllByMenuVersionIdOrderBySortOrder(draft.getId());
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Product createProduct(ProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new NotFoundException("Category not found"));

        Product product = new Product();
        product.setMenuVersion(category.getMenuVersion());
        product.setCategory(category);
        product.setName(request.name());
        product.setTranslations(request.translations() != null ? new HashMap<>(request.translations()) : new HashMap<>());
        product.setDescription(request.description());
        product.setImageUrl(request.imageUrl());
        product.setAllergens(request.allergens() != null ? new java.util.ArrayList<>(request.allergens()) : new java.util.ArrayList<>());
        product.setBasePriceMinor(request.basePriceMinor());
        if (request.currency() != null) {
            product.setCurrency(request.currency());
        }
        product.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 0);
        if (request.defaultStation() != null && !request.defaultStation().isBlank()) {
            product.setDefaultStation(com.rubsaltech.smartdine.printing.service.StationPrinterService.normalize(request.defaultStation()));
        }
        if (request.productType() != null) {
            product.setProductType(request.productType());
        }
        product.setTaxRateBps(request.taxRateBps());
        product.setTaxInclusive(Boolean.TRUE.equals(request.taxInclusive()));
        return productRepository.save(product);
    }

    // Not readOnly: the first read after a publish creates (and must persist) the new draft.
    @Transactional
    public List<Product> listDraftProducts(UUID tenantId) {
        MenuVersion draft = menuVersionService.getOrCreateDraft(tenantId);
        return productRepository.findAllByMenuVersionIdOrderBySortOrder(draft.getId());
    }
}
