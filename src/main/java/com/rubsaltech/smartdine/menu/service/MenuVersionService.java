package com.rubsaltech.smartdine.menu.service;

import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.Category;
import com.rubsaltech.smartdine.menu.MenuVersion;
import com.rubsaltech.smartdine.menu.MenuVersionStatus;
import com.rubsaltech.smartdine.menu.ModifierGroup;
import com.rubsaltech.smartdine.menu.ModifierOption;
import com.rubsaltech.smartdine.menu.ModifierRule;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.ProductBranchSetting;
import com.rubsaltech.smartdine.menu.ProductModifierGroup;
import com.rubsaltech.smartdine.menu.ProductModifierOptionOverride;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierConfig;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierResolver;
import com.rubsaltech.smartdine.menu.repository.CategoryRepository;
import com.rubsaltech.smartdine.menu.repository.MenuVersionRepository;
import com.rubsaltech.smartdine.menu.repository.ModifierGroupRepository;
import com.rubsaltech.smartdine.menu.repository.ModifierOptionRepository;
import com.rubsaltech.smartdine.menu.repository.ModifierRuleRepository;
import com.rubsaltech.smartdine.menu.repository.ProductBranchSettingRepository;
import com.rubsaltech.smartdine.menu.repository.ProductModifierGroupRepository;
import com.rubsaltech.smartdine.menu.repository.ProductModifierOptionOverrideRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BO-03: "draft changes validated; publish creates version; all channels receive
 * permitted menu." A draft is a full copy of the last published catalog (or
 * empty, for a brand new tenant) so managers can edit freely without touching
 * what channels are currently serving, then publish atomically.
 */
@Service
public class MenuVersionService {

    private final MenuVersionRepository menuVersionRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ModifierGroupRepository modifierGroupRepository;
    private final ModifierOptionRepository modifierOptionRepository;
    private final ProductBranchSettingRepository productBranchSettingRepository;
    private final ProductModifierGroupRepository productModifierGroupRepository;
    private final ProductModifierOptionOverrideRepository optionOverrideRepository;
    private final ModifierRuleRepository modifierRuleRepository;
    private final ProductModifierResolver productModifierResolver;
    private final ComboService comboService;

    public MenuVersionService(MenuVersionRepository menuVersionRepository, CategoryRepository categoryRepository,
                               ProductRepository productRepository, ModifierGroupRepository modifierGroupRepository,
                               ModifierOptionRepository modifierOptionRepository,
                               ProductBranchSettingRepository productBranchSettingRepository,
                               ProductModifierGroupRepository productModifierGroupRepository,
                               ProductModifierOptionOverrideRepository optionOverrideRepository,
                               ModifierRuleRepository modifierRuleRepository,
                               ProductModifierResolver productModifierResolver, ComboService comboService) {
        this.menuVersionRepository = menuVersionRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.modifierGroupRepository = modifierGroupRepository;
        this.modifierOptionRepository = modifierOptionRepository;
        this.productBranchSettingRepository = productBranchSettingRepository;
        this.productModifierGroupRepository = productModifierGroupRepository;
        this.optionOverrideRepository = optionOverrideRepository;
        this.modifierRuleRepository = modifierRuleRepository;
        this.productModifierResolver = productModifierResolver;
        this.comboService = comboService;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public MenuVersion getOrCreateDraft(UUID tenantId) {
        return menuVersionRepository.findByTenantIdAndStatus(tenantId, MenuVersionStatus.DRAFT)
                .orElseGet(() -> {
                    // Only one request may create the draft; the others wait, then use the one it made.
                    menuVersionRepository.lockDraftCreation(tenantId);
                    return menuVersionRepository.findByTenantIdAndStatus(tenantId, MenuVersionStatus.DRAFT)
                            .orElseGet(() -> createDraft(tenantId));
                });
    }

    private MenuVersion createDraft(UUID tenantId) {
        int nextVersionNumber = menuVersionRepository.findTopByTenantIdOrderByVersionNumberDesc(tenantId)
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);

        MenuVersion newDraft = new MenuVersion();
        newDraft.setVersionNumber(nextVersionNumber);
        newDraft.setStatus(MenuVersionStatus.DRAFT);
        final MenuVersion savedDraft = menuVersionRepository.save(newDraft);

        menuVersionRepository.findByTenantIdAndStatus(tenantId, MenuVersionStatus.PUBLISHED)
                .ifPresent(published -> cloneInto(published, savedDraft));

        return savedDraft;
    }

    private void cloneInto(MenuVersion source, MenuVersion target) {
        Map<UUID, Category> categoryMap = new HashMap<>();
        for (Category original : categoryRepository.findAllByMenuVersionIdOrderBySortOrder(source.getId())) {
            Category copy = new Category();
            copy.setMenuVersion(target);
            copy.setName(original.getName());
            copy.setTranslations(new HashMap<>(original.getTranslations()));
            copy.setSortOrder(original.getSortOrder());
            categoryMap.put(original.getId(), categoryRepository.save(copy));
        }

        Map<UUID, Product> productMap = new HashMap<>();
        for (Product original : productRepository.findAllByMenuVersionIdOrderBySortOrder(source.getId())) {
            Product copy = new Product();
            copy.setMenuVersion(target);
            copy.setCategory(categoryMap.get(original.getCategory().getId()));
            copy.setName(original.getName());
            copy.setTranslations(new HashMap<>(original.getTranslations()));
            copy.setDescription(original.getDescription());
            copy.setImageUrl(original.getImageUrl());
            copy.setAllergens(new java.util.ArrayList<>(original.getAllergens()));
            copy.setBasePriceMinor(original.getBasePriceMinor());
            copy.setCurrency(original.getCurrency());
            copy.setSortOrder(original.getSortOrder());
            copy.setDefaultStation(original.getDefaultStation());
            copy.setProductType(original.getProductType());
            copy.setTaxRateBps(original.getTaxRateBps());
            copy.setTaxInclusive(original.isTaxInclusive());
            productMap.put(original.getId(), productRepository.save(copy));
        }
        carryForwardBranchSettings(productMap);

        cloneModifiers(source, target, productMap);
        comboService.cloneInto(source, target, productMap);
    }

    /** Groups, options, product links (+ option overrides) and rules, with every reference remapped. */
    private void cloneModifiers(MenuVersion source, MenuVersion target, Map<UUID, Product> productMap) {
        Map<UUID, ModifierGroup> groupMap = new HashMap<>();
        Map<UUID, ModifierOption> optionMap = new HashMap<>();
        for (ModifierGroup original : modifierGroupRepository.findAllByMenuVersionIdOrderBySortOrder(source.getId())) {
            ModifierGroup copy = new ModifierGroup();
            copy.setMenuVersion(target);
            copy.setName(original.getName());
            copy.setMinSelect(original.getMinSelect());
            copy.setMaxSelect(original.getMaxSelect());
            copy.setRequired(original.isRequired());
            copy.setSortOrder(original.getSortOrder());
            ModifierGroup savedGroup = modifierGroupRepository.save(copy);
            groupMap.put(original.getId(), savedGroup);

            for (ModifierOption originalOption : modifierOptionRepository
                    .findAllByModifierGroupIdOrderBySortOrder(original.getId())) {
                ModifierOption optionCopy = new ModifierOption();
                optionCopy.setModifierGroup(savedGroup);
                optionCopy.setName(originalOption.getName());
                optionCopy.setPriceDeltaMinor(originalOption.getPriceDeltaMinor());
                optionCopy.setSortOrder(originalOption.getSortOrder());
                optionMap.put(originalOption.getId(), modifierOptionRepository.save(optionCopy));
            }
        }

        for (ProductModifierGroup original : productModifierGroupRepository.findAllByMenuVersionId(source.getId())) {
            ProductModifierGroup copy = new ProductModifierGroup();
            copy.setMenuVersion(target);
            copy.setProduct(productMap.get(original.getProduct().getId()));
            copy.setModifierGroup(groupMap.get(original.getModifierGroup().getId()));
            copy.setSortOrder(original.getSortOrder());
            copy.setMinSelectOverride(original.getMinSelectOverride());
            copy.setMaxSelectOverride(original.getMaxSelectOverride());
            copy.setRequiredOverride(original.getRequiredOverride());
            ProductModifierGroup savedLink = productModifierGroupRepository.save(copy);

            for (ProductModifierOptionOverride ov : optionOverrideRepository.findAllByProductModifierGroupId(original.getId())) {
                ProductModifierOptionOverride ovCopy = new ProductModifierOptionOverride();
                ovCopy.setProductModifierGroup(savedLink);
                ovCopy.setModifierOption(optionMap.get(ov.getModifierOption().getId()));
                ovCopy.setPriceDeltaMinor(ov.getPriceDeltaMinor());
                ovCopy.setEnabled(ov.isEnabled());
                optionOverrideRepository.save(ovCopy);
            }
        }

        for (ModifierRule original : modifierRuleRepository.findAllByMenuVersionId(source.getId())) {
            ModifierRule copy = new ModifierRule();
            copy.setMenuVersion(target);
            copy.setProduct(original.getProduct() != null ? productMap.get(original.getProduct().getId()) : null);
            copy.setRuleType(original.getRuleType());
            copy.setOption(optionMap.get(original.getOption().getId()));
            copy.setTargetOption(optionMap.get(original.getTargetOption().getId()));
            modifierRuleRepository.save(copy);
        }
    }

    private void carryForwardBranchSettings(Map<UUID, Product> productMap) {
        for (Map.Entry<UUID, Product> entry : productMap.entrySet()) {
            UUID oldProductId = entry.getKey();
            Product newProduct = entry.getValue();
            for (ProductBranchSetting original : productBranchSettingRepository.findAllByProductId(oldProductId)) {
                ProductBranchSetting copy = new ProductBranchSetting();
                copy.setBranch(original.getBranch());
                copy.setProduct(newProduct);
                copy.setPriceMinor(original.getPriceMinor());
                copy.setTaxRateBps(original.getTaxRateBps());
                copy.setTillEnabled(original.isTillEnabled());
                copy.setKioskEnabled(original.isKioskEnabled());
                copy.setOnlineEnabled(original.isOnlineEnabled());
                copy.setSoldOut(original.isSoldOut());
                productBranchSettingRepository.save(copy);
            }
        }
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public MenuVersion publish(UUID tenantId, UUID draftVersionId) {
        MenuVersion draft = menuVersionRepository.findById(draftVersionId)
                .orElseThrow(() -> new NotFoundException("Menu version not found"));
        if (draft.getStatus() != MenuVersionStatus.DRAFT) {
            throw new ConflictException("Only a draft version can be published");
        }

        validate(draft);

        menuVersionRepository.findByTenantIdAndStatus(tenantId, MenuVersionStatus.PUBLISHED)
                .ifPresent(previous -> {
                    previous.setStatus(MenuVersionStatus.ARCHIVED);
                    menuVersionRepository.save(previous);
                });

        draft.setStatus(MenuVersionStatus.PUBLISHED);
        draft.setPublishedAt(Instant.now());
        return menuVersionRepository.save(draft);
    }

    private void validate(MenuVersion draft) {
        List<Product> products = productRepository.findAllByMenuVersionIdOrderBySortOrder(draft.getId());
        for (Product product : products) {
            if (product.getBasePriceMinor() == null || product.getBasePriceMinor() <= 0) {
                throw new ConflictException("Product '" + product.getName() + "' has no valid price");
            }
            if (product.getCategory() == null) {
                throw new ConflictException("Product '" + product.getName() + "' is missing a category");
            }
        }
        comboService.validateForPublish(products);
        for (ModifierGroup group : modifierGroupRepository.findAllByMenuVersionIdOrderBySortOrder(draft.getId())) {
            List<ModifierOption> options = modifierOptionRepository.findAllByModifierGroupIdOrderBySortOrder(group.getId());
            if (options.isEmpty()) {
                throw new ConflictException("Modifier group '" + group.getName() + "' has no options");
            }
        }
        // Each product must be orderable: enough enabled options to satisfy every group's minimum.
        for (Product product : products) {
            ProductModifierConfig config = productModifierResolver.resolve(product.getId());
            for (ProductModifierConfig.Group group : config.groups()) {
                if (group.options().size() < group.minSelect()) {
                    throw new ConflictException("'" + product.getName() + "': modifier group '" + group.name()
                            + "' needs " + group.minSelect() + " selection(s) but only " + group.options().size()
                            + " option(s) are enabled for this product");
                }
            }
        }
    }
}
