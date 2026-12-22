package com.rubsaltech.smartdine.menu.service;

import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.Category;
import com.rubsaltech.smartdine.menu.MenuVersion;
import com.rubsaltech.smartdine.menu.MenuVersionStatus;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.ProductBranchSetting;
import com.rubsaltech.smartdine.menu.SalesChannel;
import com.rubsaltech.smartdine.menu.dto.PublicMenuView;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierConfig;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierResolver;
import com.rubsaltech.smartdine.menu.repository.CategoryRepository;
import com.rubsaltech.smartdine.menu.repository.MenuVersionRepository;
import com.rubsaltech.smartdine.menu.repository.ProductBranchSettingRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code GET /branches/{id}/menu} (POS-02/KSK-03/WEB-02): the published
 * catalog, narrowed to what this branch sells on the requested channel, with
 * the branch's own price/tax and sold-out state. Runs with no TenantContext
 * (public/device callers), so every lookup below scopes explicitly by id
 * rather than relying on the Hibernate tenant filter.
 */
@Service
public class PublicMenuService {

    private final BranchRepository branchRepository;
    private final MenuVersionRepository menuVersionRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductModifierResolver productModifierResolver;
    private final ProductBranchSettingRepository productBranchSettingRepository;
    private final com.rubsaltech.smartdine.menu.repository.ComboSlotRepository comboSlotRepository;
    private final com.rubsaltech.smartdine.menu.repository.ComboSlotOptionRepository comboSlotOptionRepository;

    public PublicMenuService(BranchRepository branchRepository, MenuVersionRepository menuVersionRepository,
                              CategoryRepository categoryRepository, ProductRepository productRepository,
                              ProductModifierResolver productModifierResolver,
                              ProductBranchSettingRepository productBranchSettingRepository,
                              com.rubsaltech.smartdine.menu.repository.ComboSlotRepository comboSlotRepository,
                              com.rubsaltech.smartdine.menu.repository.ComboSlotOptionRepository comboSlotOptionRepository) {
        this.branchRepository = branchRepository;
        this.menuVersionRepository = menuVersionRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.productModifierResolver = productModifierResolver;
        this.productBranchSettingRepository = productBranchSettingRepository;
        this.comboSlotRepository = comboSlotRepository;
        this.comboSlotOptionRepository = comboSlotOptionRepository;
    }

    @Transactional(readOnly = true)
    public PublicMenuView getMenu(UUID branchId, SalesChannel channel) {
        Branch branch = branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"));
        MenuVersion published = menuVersionRepository.findByTenantIdAndStatus(branch.getTenantId(), MenuVersionStatus.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("No published menu for this branch"));

        List<Product> allProducts = productRepository.findAllByMenuVersionIdOrderBySortOrder(published.getId());
        List<UUID> productIds = allProducts.stream().map(Product::getId).toList();
        Map<UUID, ProductBranchSetting> settingsByProductId = productBranchSettingRepository
                .findAllByBranchIdAndProductIdIn(branchId, productIds).stream()
                .collect(Collectors.toMap(s -> s.getProduct().getId(), s -> s));

        // a combo is sellable only while every one of its parts still has something available at this branch
        Map<UUID, List<PublicMenuView.ComboSlotView>> comboSlots = new java.util.HashMap<>();
        for (Product p : allProducts) {
            if (p.isCombo()) {
                comboSlots.put(p.getId(), comboSlotsFor(p, settingsByProductId));
            }
        }
        Map<UUID, List<Product>> productsByCategory = allProducts.stream()
                .filter(p -> isAvailable(settingsByProductId.get(p.getId()), channel))
                .filter(p -> !p.isCombo() || isComboFillable(comboSlots.get(p.getId())))
                .collect(Collectors.groupingBy(p -> p.getCategory().getId()));

        List<PublicMenuView.CategoryView> categoryViews = categoryRepository
                .findAllByMenuVersionIdOrderBySortOrder(published.getId()).stream()
                .filter(c -> productsByCategory.containsKey(c.getId()))
                .map(c -> toCategoryView(c, productsByCategory.get(c.getId()), settingsByProductId, comboSlots))
                .toList();

        return new PublicMenuView(branchId, published.getVersionNumber(), categoryViews);
    }

    private boolean isAvailable(ProductBranchSetting setting, SalesChannel channel) {
        if (setting == null || setting.isSoldOut()) {
            return false;
        }
        return switch (channel) {
            case TILL -> setting.isTillEnabled();
            case KIOSK -> setting.isKioskEnabled();
            case ONLINE -> setting.isOnlineEnabled();
        };
    }

    private List<PublicMenuView.ComboSlotView> comboSlotsFor(Product combo, Map<UUID, ProductBranchSetting> settings) {
        return comboSlotRepository.findAllByComboProductIdOrderBySortOrderAsc(combo.getId()).stream()
                .map(slot -> new PublicMenuView.ComboSlotView(slot.getId(), slot.getName(), slot.getQuantity(),
                        comboSlotOptionRepository.findAllBySlotIdOrderBySortOrderAsc(slot.getId()).stream()
                                .filter(o -> {
                                    ProductBranchSetting s = settings.get(o.getProduct().getId());
                                    return s != null && !s.isSoldOut();
                                })
                                .map(o -> {
                                    ProductModifierConfig config = productModifierResolver.resolve(o.getProduct().getId());
                                    return new PublicMenuView.ComboChoiceView(o.getProduct().getId(), o.getProduct().getName(),
                                            o.getProduct().getDescription(), o.getProduct().getImageUrl(), o.getUpchargeMinor(),
                                            groupViews(config), ruleViews(config));
                                })
                                .toList()))
                .toList();
    }

    private static boolean isComboFillable(List<PublicMenuView.ComboSlotView> slots) {
        return slots != null && !slots.isEmpty() && slots.stream().noneMatch(s -> s.options().isEmpty());
    }

    private PublicMenuView.CategoryView toCategoryView(Category category, List<Product> products,
                                                         Map<UUID, ProductBranchSetting> settingsByProductId,
                                                         Map<UUID, List<PublicMenuView.ComboSlotView>> comboSlots) {
        List<PublicMenuView.ProductView> productViews = products.stream()
                .map(p -> toProductView(p, settingsByProductId.get(p.getId()), comboSlots.get(p.getId())))
                .toList();
        return new PublicMenuView.CategoryView(category.getId(), category.getName(), category.getTranslations(), productViews);
    }

    private PublicMenuView.ProductView toProductView(Product product, ProductBranchSetting setting,
                                                     List<PublicMenuView.ComboSlotView> comboSlots) {
        ProductModifierConfig config = productModifierResolver.resolve(product.getId());
        List<PublicMenuView.ModifierGroupView> groupViews = groupViews(config);
        List<PublicMenuView.ModifierRuleView> ruleViews = ruleViews(config);

        return new PublicMenuView.ProductView(
                product.getId(), product.getName(), product.getTranslations(), product.getDescription(),
                product.getImageUrl(), product.getAllergens(), setting.getPriceMinor(), setting.getTaxRateBps(),
                product.getCurrency(), groupViews, ruleViews, product.getProductType().name(),
                product.isCombo() ? comboSlots : null, product.isTaxInclusive());
    }

    private static List<PublicMenuView.ModifierGroupView> groupViews(ProductModifierConfig config) {
        return config.groups().stream()
                .map(g -> new PublicMenuView.ModifierGroupView(g.id(), g.name(), g.minSelect(), g.maxSelect(), g.required(),
                        g.options().stream()
                                .map(o -> new PublicMenuView.ModifierOptionView(o.id(), o.name(), o.priceDeltaMinor()))
                                .toList()))
                .toList();
    }

    private static List<PublicMenuView.ModifierRuleView> ruleViews(ProductModifierConfig config) {
        return config.rules().stream()
                .map(r -> new PublicMenuView.ModifierRuleView(r.type().name(), r.optionId(), r.targetOptionId()))
                .toList();
    }
}
