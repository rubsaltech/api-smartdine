package com.rubsaltech.smartdine.menu.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.Category;
import com.rubsaltech.smartdine.menu.MenuVersion;
import com.rubsaltech.smartdine.menu.MenuVersionStatus;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.ProductBranchSetting;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.BranchSettingView;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.CategoryUpdateRequest;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.ProductOverview;
import com.rubsaltech.smartdine.menu.dto.ProductRequest;
import com.rubsaltech.smartdine.menu.repository.CategoryRepository;
import com.rubsaltech.smartdine.menu.repository.ProductBranchSettingRepository;
import com.rubsaltech.smartdine.menu.repository.ProductModifierGroupRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BO-03/04: edit and delete within the current draft. Published versions are never changed in
 * place - edits land in the draft and go live with the next publish, like creation does.
 */
@Service
public class MenuEditingService {

    private final MenuVersionService menuVersionService;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductBranchSettingRepository productBranchSettingRepository;
    private final ProductModifierGroupRepository productModifierGroupRepository;
    private final ModifierService modifierService;
    private final ComboService comboService;

    public MenuEditingService(MenuVersionService menuVersionService, CategoryRepository categoryRepository,
                              ProductRepository productRepository,
                              ProductBranchSettingRepository productBranchSettingRepository,
                              ProductModifierGroupRepository productModifierGroupRepository,
                              ModifierService modifierService, ComboService comboService) {
        this.menuVersionService = menuVersionService;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.productBranchSettingRepository = productBranchSettingRepository;
        this.productModifierGroupRepository = productModifierGroupRepository;
        this.modifierService = modifierService;
        this.comboService = comboService;
    }

    // Not readOnly: the first read after a publish creates (and must persist) the new draft.
    @Transactional
    public List<ProductOverview> productOverview(UUID tenantId) {
        MenuVersion draft = menuVersionService.getOrCreateDraft(tenantId);
        List<ProductOverview> rows = new ArrayList<>();
        for (Product p : productRepository.findAllByMenuVersionIdOrderBySortOrder(draft.getId())) {
            List<BranchSettingView> settings = productBranchSettingRepository.findAllByProductId(p.getId()).stream()
                    .map(s -> new BranchSettingView(s.getBranch().getId(), s.getPriceMinor(), s.getTaxRateBps(),
                            s.isTillEnabled(), s.isKioskEnabled(), s.isOnlineEnabled(), s.isSoldOut()))
                    .toList();
            int groups = productModifierGroupRepository.findAllByProductIdOrderBySortOrder(p.getId()).size();
            rows.add(new ProductOverview(p.getId(), p.getCategory().getId(), p.getName(), p.getDescription(),
                    p.getImageUrl(), p.getBasePriceMinor(), p.getCurrency(), p.getDefaultStation(), p.getSortOrder(),
                    groups, settings, p.getProductType(), p.isCombo() ? comboService.slotCount(p.getId()) : 0,
                    p.getTaxRateBps(), p.isTaxInclusive()));
        }
        return rows;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Product updateProduct(UUID id, ProductRequest request) {
        Product product = draftProduct(id);
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new NotFoundException("Category not found"));
        if (!category.getMenuVersion().getId().equals(product.getMenuVersion().getId())) {
            throw new BadRequestException("Category belongs to a different menu version");
        }
        if (request.productType() != null && request.productType() != product.getProductType()) {
            comboService.onTypeChange(product, request.productType());
            product.setProductType(request.productType());
        }
        product.setCategory(category);
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setImageUrl(request.imageUrl() == null || request.imageUrl().isBlank() ? null : request.imageUrl().trim());
        product.setBasePriceMinor(request.basePriceMinor());
        if (request.taxRateBps() != null) {
            product.setTaxRateBps(request.taxRateBps());
        }
        if (request.taxInclusive() != null) {
            product.setTaxInclusive(request.taxInclusive());
        }
        if (request.sortOrder() != null) {
            product.setSortOrder(request.sortOrder());
        }
        if (request.defaultStation() != null && !request.defaultStation().isBlank()) {
            product.setDefaultStation(com.rubsaltech.smartdine.printing.service.StationPrinterService.normalize(request.defaultStation()));
        }
        if (request.translations() != null) {
            product.setTranslations(new HashMap<>(request.translations()));
        }
        if (request.allergens() != null) {
            product.setAllergens(new ArrayList<>(request.allergens()));
        }
        return productRepository.save(product);
    }

    /** Removes a draft product with its modifier links, product rules and branch prices (drafts are never ordered from). */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void deleteProduct(UUID id) {
        Product product = draftProduct(id);
        comboService.beforeDelete(product); // refuses while a combo still offers it
        modifierService.detachAll(id); // the reusable groups themselves stay
        List<ProductBranchSetting> settings = productBranchSettingRepository.findAllByProductId(id);
        productBranchSettingRepository.deleteAll(settings);
        productRepository.delete(product);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Category updateCategory(UUID id, CategoryUpdateRequest request) {
        Category category = categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
        requireDraft(category.getMenuVersion());
        category.setName(request.name().trim());
        if (request.sortOrder() != null) {
            category.setSortOrder(request.sortOrder());
        }
        return categoryRepository.save(category);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void deleteCategory(UUID id) {
        Category category = categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
        requireDraft(category.getMenuVersion());
        if (!productRepository.findAllByCategoryIdOrderBySortOrder(id).isEmpty()) {
            throw new ConflictException("Move or delete this category's items first");
        }
        categoryRepository.delete(category);
    }

    private Product draftProduct(UUID id) {
        Product product = productRepository.findById(id).orElseThrow(() -> new NotFoundException("Product not found"));
        requireDraft(product.getMenuVersion());
        return product;
    }

    private static void requireDraft(MenuVersion version) {
        if (version.getStatus() != MenuVersionStatus.DRAFT) {
            throw new ConflictException("This item belongs to a published menu - reload the page to edit the draft");
        }
    }
}
