package com.rubsaltech.smartdine.menu.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.MenuVersion;
import com.rubsaltech.smartdine.menu.MenuVersionStatus;
import com.rubsaltech.smartdine.menu.ModifierGroup;
import com.rubsaltech.smartdine.menu.ModifierOption;
import com.rubsaltech.smartdine.menu.ModifierRule;
import com.rubsaltech.smartdine.menu.ModifierRuleType;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.ProductModifierGroup;
import com.rubsaltech.smartdine.menu.ProductModifierOptionOverride;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.ModifierGroupUpdateRequest;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.ModifierOptionUpdateRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.LinkedProduct;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ModifierGroupView;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ModifierRuleRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ModifierRuleView;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.OptionOverrideRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.OptionOverrideView;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ProductModifierLinkRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ProductModifierLinkView;
import com.rubsaltech.smartdine.menu.dto.ModifierGroupRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierOptionRequest;
import com.rubsaltech.smartdine.menu.repository.ModifierGroupRepository;
import com.rubsaltech.smartdine.menu.repository.ModifierOptionRepository;
import com.rubsaltech.smartdine.menu.repository.ModifierRuleRepository;
import com.rubsaltech.smartdine.menu.repository.ProductModifierGroupRepository;
import com.rubsaltech.smartdine.menu.repository.ProductModifierOptionOverrideRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BO-04: reusable modifier groups. Flow: categories → products → modifier groups (with options),
 * then attach each group to any number of products. A link may override limits, option prices
 * and option availability per product; rules (EXCLUDES / REQUIRES) live at group level or per
 * product. Everything is edited in the current draft and goes live on publish.
 */
@Service
public class ModifierService {

    private final MenuVersionService menuVersionService;
    private final ProductRepository productRepository;
    private final ModifierGroupRepository groupRepository;
    private final ModifierOptionRepository optionRepository;
    private final ProductModifierGroupRepository linkRepository;
    private final ProductModifierOptionOverrideRepository overrideRepository;
    private final ModifierRuleRepository ruleRepository;

    public ModifierService(MenuVersionService menuVersionService, ProductRepository productRepository,
                           ModifierGroupRepository groupRepository, ModifierOptionRepository optionRepository,
                           ProductModifierGroupRepository linkRepository,
                           ProductModifierOptionOverrideRepository overrideRepository,
                           ModifierRuleRepository ruleRepository) {
        this.menuVersionService = menuVersionService;
        this.productRepository = productRepository;
        this.groupRepository = groupRepository;
        this.optionRepository = optionRepository;
        this.linkRepository = linkRepository;
        this.overrideRepository = overrideRepository;
        this.ruleRepository = ruleRepository;
    }

    // ---------------------------------------------------------------- groups

    // Not readOnly: the first read after a publish creates (and must persist) the new draft.
    @Transactional
    public List<ModifierGroupView> listGroups(UUID tenantId) {
        MenuVersion draft = menuVersionService.getOrCreateDraft(tenantId);
        List<ModifierRule> rules = ruleRepository.findAllByMenuVersionId(draft.getId());
        return groupRepository.findAllByMenuVersionIdOrderBySortOrder(draft.getId()).stream()
                .map(g -> toView(g, rules))
                .toList();
    }

    @Transactional(readOnly = true)
    public ModifierGroupView getGroup(UUID id) {
        ModifierGroup group = group(id);
        return toView(group, ruleRepository.findAllByMenuVersionId(group.getMenuVersion().getId()));
    }

    private ModifierGroupView toView(ModifierGroup g, List<ModifierRule> versionRules) {
        List<ModifierOption> options = optionRepository.findAllByModifierGroupIdOrderBySortOrder(g.getId());
        Set<UUID> optionIds = options.stream().map(ModifierOption::getId).collect(Collectors.toSet());
        int ruleCount = (int) versionRules.stream()
                .filter(r -> r.getProduct() == null && optionIds.contains(r.getOption().getId()))
                .count();
        List<LinkedProduct> products = linkRepository.findAllByModifierGroupId(g.getId()).stream()
                .map(l -> new LinkedProduct(l.getProduct().getId(), l.getProduct().getName()))
                .sorted(Comparator.comparing(LinkedProduct::name))
                .toList();
        return new ModifierGroupView(g.getId(), g.getName(), g.getMinSelect(), g.getMaxSelect(), g.isRequired(),
                g.getSortOrder(), options.size(), ruleCount, products);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ModifierGroup createGroup(UUID tenantId, ModifierGroupRequest request) {
        validateLimits(request.minSelect(), request.maxSelect(), request.required());
        MenuVersion draft = menuVersionService.getOrCreateDraft(tenantId);
        ModifierGroup group = new ModifierGroup();
        group.setMenuVersion(draft);
        group.setName(request.name().trim());
        group.setMinSelect(normalizedMin(request.minSelect(), request.required()));
        group.setMaxSelect(request.maxSelect());
        group.setRequired(request.required());
        group.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 0);
        group = groupRepository.save(group);
        if (request.productIds() != null) {
            for (UUID productId : new HashSet<>(request.productIds())) {
                attach(productId, group.getId(), null);
            }
        }
        return group;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ModifierGroup updateGroup(UUID id, ModifierGroupUpdateRequest request) {
        ModifierGroup group = group(id);
        requireDraft(group.getMenuVersion());
        validateLimits(request.minSelect(), request.maxSelect(), request.required());
        group.setName(request.name().trim());
        group.setMinSelect(normalizedMin(request.minSelect(), request.required()));
        group.setMaxSelect(request.maxSelect());
        group.setRequired(request.required());
        return groupRepository.save(group);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void deleteGroup(UUID id) {
        ModifierGroup group = group(id);
        requireDraft(group.getMenuVersion());
        for (ProductModifierGroup link : linkRepository.findAllByModifierGroupId(id)) {
            deleteLink(link);
        }
        for (ModifierOption option : optionRepository.findAllByModifierGroupIdOrderBySortOrder(id)) {
            deleteOptionCascade(option);
        }
        groupRepository.delete(group);
    }

    // ---------------------------------------------------------------- options

    @Transactional(readOnly = true)
    public List<ModifierOption> listOptions(UUID groupId) {
        return optionRepository.findAllByModifierGroupIdOrderBySortOrder(groupId);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ModifierOption createOption(ModifierOptionRequest request) {
        ModifierGroup group = group(request.modifierGroupId());
        requireDraft(group.getMenuVersion());
        ModifierOption option = new ModifierOption();
        option.setModifierGroup(group);
        option.setName(request.name().trim());
        option.setPriceDeltaMinor(request.priceDeltaMinor());
        option.setSortOrder(request.sortOrder() != null ? request.sortOrder()
                : optionRepository.findAllByModifierGroupIdOrderBySortOrder(group.getId()).size());
        return optionRepository.save(option);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ModifierOption updateOption(UUID id, ModifierOptionUpdateRequest request) {
        ModifierOption option = option(id);
        requireDraft(option.getModifierGroup().getMenuVersion());
        option.setName(request.name().trim());
        option.setPriceDeltaMinor(request.priceDeltaMinor());
        return optionRepository.save(option);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void deleteOption(UUID id) {
        ModifierOption option = option(id);
        requireDraft(option.getModifierGroup().getMenuVersion());
        deleteOptionCascade(option);
    }

    private void deleteOptionCascade(ModifierOption option) {
        overrideRepository.deleteAll(overrideRepository.findAllByModifierOptionId(option.getId()));
        ruleRepository.deleteAll(ruleRepository.findAllTouchingOptions(List.of(option.getId())));
        optionRepository.delete(option);
    }

    // ---------------------------------------------------------------- product links

    @Transactional(readOnly = true)
    public List<ProductModifierLinkView> linksForProduct(UUID productId) {
        return linkRepository.findAllByProductIdOrderBySortOrder(productId).stream().map(this::toLinkView).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductModifierLinkView> linksForGroup(UUID groupId) {
        return linkRepository.findAllByModifierGroupId(groupId).stream()
                .map(this::toLinkView)
                .sorted(Comparator.comparing(ProductModifierLinkView::productName))
                .toList();
    }

    /** Attaches the group to the product, or updates the existing link's overrides. */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ProductModifierLinkView attach(UUID productId, UUID groupId, ProductModifierLinkRequest request) {
        Product product = productRepository.findById(productId).orElseThrow(() -> new NotFoundException("Product not found"));
        ModifierGroup group = group(groupId);
        requireDraft(product.getMenuVersion());
        if (!product.getMenuVersion().getId().equals(group.getMenuVersion().getId())) {
            throw new BadRequestException("Product and modifier group belong to different menu versions");
        }

        ProductModifierGroup link = linkRepository.findByProductIdAndModifierGroupId(productId, groupId).orElseGet(() -> {
            ProductModifierGroup created = new ProductModifierGroup();
            created.setMenuVersion(product.getMenuVersion());
            created.setProduct(product);
            created.setModifierGroup(group);
            created.setSortOrder(linkRepository.findAllByProductIdOrderBySortOrder(productId).size());
            return created;
        });

        if (request != null) {
            if (request.sortOrder() != null) {
                link.setSortOrder(request.sortOrder());
            }
            link.setMinSelectOverride(request.minSelectOverride());
            link.setMaxSelectOverride(request.maxSelectOverride());
            link.setRequiredOverride(request.requiredOverride());
            validateLimits(link.effectiveMinSelect(), link.effectiveMaxSelect(), link.effectiveRequired());
        }
        link = linkRepository.save(link);

        if (request != null && request.optionOverrides() != null) {
            replaceOptionOverrides(link, request.optionOverrides());
        }
        return toLinkView(link);
    }

    private void replaceOptionOverrides(ProductModifierGroup link, List<OptionOverrideRequest> requested) {
        Map<UUID, ModifierOption> groupOptions = optionRepository
                .findAllByModifierGroupIdOrderBySortOrder(link.getModifierGroup().getId()).stream()
                .collect(Collectors.toMap(ModifierOption::getId, Function.identity()));
        overrideRepository.deleteAll(overrideRepository.findAllByProductModifierGroupId(link.getId()));
        overrideRepository.flush();

        Set<UUID> seen = new HashSet<>();
        for (OptionOverrideRequest r : requested) {
            ModifierOption option = groupOptions.get(r.optionId());
            if (option == null) {
                throw new BadRequestException("Option does not belong to group '" + link.getModifierGroup().getName() + "'");
            }
            if (!seen.add(r.optionId())) {
                continue;
            }
            boolean samePrice = r.priceDeltaMinor() == null || r.priceDeltaMinor().equals(option.getPriceDeltaMinor());
            if (r.enabled() && samePrice) {
                continue; // nothing differs from the group default - don't store a no-op row
            }
            if (r.priceDeltaMinor() != null && r.priceDeltaMinor() < 0) {
                throw new BadRequestException("Option price cannot be negative");
            }
            ProductModifierOptionOverride override = new ProductModifierOptionOverride();
            override.setProductModifierGroup(link);
            override.setModifierOption(option);
            override.setPriceDeltaMinor(samePrice ? null : r.priceDeltaMinor());
            override.setEnabled(r.enabled());
            overrideRepository.save(override);
        }
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void detach(UUID productId, UUID groupId) {
        ProductModifierGroup link = linkRepository.findByProductIdAndModifierGroupId(productId, groupId)
                .orElseThrow(() -> new NotFoundException("This group is not attached to the product"));
        requireDraft(link.getMenuVersion());
        deleteLink(link);
    }

    /** Removes every link of a product (used when the product itself is deleted). */
    @Transactional
    public void detachAll(UUID productId) {
        for (ProductModifierGroup link : linkRepository.findAllByProductIdOrderBySortOrder(productId)) {
            deleteLink(link);
        }
        ruleRepository.deleteAll(ruleRepository.findAllByProductId(productId));
    }

    private void deleteLink(ProductModifierGroup link) {
        overrideRepository.deleteAll(overrideRepository.findAllByProductModifierGroupId(link.getId()));
        // product-specific rules that point into this group can no longer apply
        Set<UUID> groupOptionIds = optionIds(link.getModifierGroup().getId());
        ruleRepository.deleteAll(ruleRepository.findAllByProductId(link.getProduct().getId()).stream()
                .filter(r -> groupOptionIds.contains(r.getOption().getId())
                        || groupOptionIds.contains(r.getTargetOption().getId()))
                .toList());
        linkRepository.delete(link);
    }

    private ProductModifierLinkView toLinkView(ProductModifierGroup link) {
        Map<UUID, ProductModifierOptionOverride> overrides = overrideRepository.findAllByProductModifierGroupId(link.getId())
                .stream().collect(Collectors.toMap(o -> o.getModifierOption().getId(), Function.identity()));
        List<OptionOverrideView> options = optionRepository
                .findAllByModifierGroupIdOrderBySortOrder(link.getModifierGroup().getId()).stream()
                .map(o -> {
                    ProductModifierOptionOverride ov = overrides.get(o.getId());
                    return new OptionOverrideView(o.getId(), o.getName(), o.getPriceDeltaMinor(),
                            ov != null ? ov.getPriceDeltaMinor() : null, ov == null || ov.isEnabled());
                })
                .toList();
        return new ProductModifierLinkView(link.getId(), link.getProduct().getId(), link.getProduct().getName(),
                link.getModifierGroup().getId(), link.getModifierGroup().getName(), link.getSortOrder(),
                link.getMinSelectOverride(), link.getMaxSelectOverride(), link.getRequiredOverride(),
                link.effectiveMinSelect(), link.effectiveMaxSelect(), link.effectiveRequired(), options);
    }

    // ---------------------------------------------------------------- rules

    /**
     * Rules relevant to a group (its group-level rules) and/or a product (its own rules plus the
     * group-level rules of every group attached to it).
     */
    // Not readOnly: the first read after a publish creates (and must persist) the new draft.
    @Transactional
    public List<ModifierRuleView> listRules(UUID tenantId, UUID groupId, UUID productId) {
        MenuVersion draft = menuVersionService.getOrCreateDraft(tenantId);
        Set<UUID> scopeOptionIds = new HashSet<>();
        if (groupId != null) {
            scopeOptionIds.addAll(optionIds(groupId));
        }
        if (productId != null) {
            linkRepository.findAllByProductIdOrderBySortOrder(productId)
                    .forEach(l -> scopeOptionIds.addAll(optionIds(l.getModifierGroup().getId())));
        }
        return ruleRepository.findAllByMenuVersionId(draft.getId()).stream()
                .filter(r -> {
                    boolean touches = scopeOptionIds.contains(r.getOption().getId())
                            || scopeOptionIds.contains(r.getTargetOption().getId());
                    if (productId != null) {
                        return r.getProduct() != null ? r.getProduct().getId().equals(productId) : touches;
                    }
                    if (groupId != null) {
                        return r.getProduct() == null && touches;
                    }
                    return true;
                })
                .map(ModifierService::toRuleView)
                .toList();
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ModifierRuleView createRule(ModifierRuleRequest request) {
        if (request.optionId().equals(request.targetOptionId())) {
            throw new BadRequestException("A rule needs two different options");
        }
        ModifierOption option = option(request.optionId());
        ModifierOption target = option(request.targetOptionId());
        MenuVersion version = option.getModifierGroup().getMenuVersion();
        requireDraft(version);
        if (!version.getId().equals(target.getModifierGroup().getMenuVersion().getId())) {
            throw new BadRequestException("Options belong to different menu versions");
        }

        Product product = null;
        if (request.productId() != null) {
            product = productRepository.findById(request.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found"));
            Set<UUID> attachedGroups = linkRepository.findAllByProductIdOrderBySortOrder(product.getId()).stream()
                    .map(l -> l.getModifierGroup().getId()).collect(Collectors.toSet());
            if (!attachedGroups.contains(option.getModifierGroup().getId())
                    || !attachedGroups.contains(target.getModifierGroup().getId())) {
                throw new BadRequestException("Both options must come from groups attached to '" + product.getName() + "'");
            }
        } else if (!option.getModifierGroup().getId().equals(target.getModifierGroup().getId())) {
            throw new BadRequestException("A group rule must link two options of the same group; "
                    + "use a product rule to link options across groups");
        }

        if (request.type() == ModifierRuleType.REQUIRES
                && option.getModifierGroup().getId().equals(target.getModifierGroup().getId())
                && option.getModifierGroup().getMaxSelect() < 2) {
            throw new BadRequestException("'" + option.getName() + "' can never require '" + target.getName()
                    + "': only one option of '" + option.getModifierGroup().getName() + "' can be selected");
        }

        UUID productId = product != null ? product.getId() : null;
        boolean duplicate = ruleRepository.findAllTouchingOptions(List.of(option.getId())).stream()
                .filter(r -> Objects.equals(r.getProduct() != null ? r.getProduct().getId() : null, productId))
                .filter(r -> r.getRuleType() == request.type())
                .anyMatch(r -> (r.getOption().getId().equals(option.getId()) && r.getTargetOption().getId().equals(target.getId()))
                        || (request.type() == ModifierRuleType.EXCLUDES
                            && r.getOption().getId().equals(target.getId()) && r.getTargetOption().getId().equals(option.getId())));
        if (duplicate) {
            throw new ConflictException("This rule already exists");
        }
        if (request.type() == ModifierRuleType.REQUIRES) {
            boolean contradicts = ruleRepository.findAllTouchingOptions(List.of(option.getId())).stream()
                    .filter(r -> r.getRuleType() == ModifierRuleType.EXCLUDES)
                    .filter(r -> r.getProduct() == null || Objects.equals(r.getProduct().getId(), productId))
                    .anyMatch(r -> Set.of(r.getOption().getId(), r.getTargetOption().getId())
                            .equals(Set.of(option.getId(), target.getId())));
            if (contradicts) {
                throw new ConflictException("'" + option.getName() + "' already excludes '" + target.getName() + "'");
            }
        } else {
            boolean contradicts = ruleRepository.findAllTouchingOptions(List.of(option.getId())).stream()
                    .filter(r -> r.getRuleType() == ModifierRuleType.REQUIRES)
                    .filter(r -> r.getProduct() == null || productId == null || Objects.equals(r.getProduct().getId(), productId))
                    .anyMatch(r -> Set.of(r.getOption().getId(), r.getTargetOption().getId())
                            .equals(Set.of(option.getId(), target.getId())));
            if (contradicts) {
                throw new ConflictException("These options already require each other - remove that rule first");
            }
        }

        ModifierRule rule = new ModifierRule();
        rule.setMenuVersion(version);
        rule.setProduct(product);
        rule.setRuleType(request.type());
        rule.setOption(option);
        rule.setTargetOption(target);
        return toRuleView(ruleRepository.save(rule));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void deleteRule(UUID id) {
        ModifierRule rule = ruleRepository.findById(id).orElseThrow(() -> new NotFoundException("Rule not found"));
        requireDraft(rule.getMenuVersion());
        ruleRepository.delete(rule);
    }

    private static ModifierRuleView toRuleView(ModifierRule r) {
        return new ModifierRuleView(r.getId(), r.getRuleType(),
                r.getOption().getId(), r.getOption().getName(), r.getOption().getModifierGroup().getId(),
                r.getTargetOption().getId(), r.getTargetOption().getName(), r.getTargetOption().getModifierGroup().getId(),
                r.getProduct() != null ? r.getProduct().getId() : null,
                r.getProduct() != null ? r.getProduct().getName() : null);
    }

    // ---------------------------------------------------------------- helpers

    private Set<UUID> optionIds(UUID groupId) {
        return optionRepository.findAllByModifierGroupIdOrderBySortOrder(groupId).stream()
                .map(ModifierOption::getId).collect(Collectors.toSet());
    }

    private static void validateLimits(int min, int max, boolean required) {
        if (max < 1) {
            throw new BadRequestException("Maximum selections must be at least 1");
        }
        if (normalizedMin(min, required) > max) {
            throw new BadRequestException("Minimum selections cannot exceed the maximum");
        }
    }

    private static int normalizedMin(int min, boolean required) {
        return required ? Math.max(1, min) : min;
    }

    private ModifierGroup group(UUID id) {
        return groupRepository.findById(id).orElseThrow(() -> new NotFoundException("Modifier group not found"));
    }

    private ModifierOption option(UUID id) {
        return optionRepository.findById(id).orElseThrow(() -> new NotFoundException("Modifier option not found"));
    }

    private static void requireDraft(MenuVersion version) {
        if (version.getStatus() != MenuVersionStatus.DRAFT) {
            throw new ConflictException("This item belongs to a published menu - reload the page to edit the draft");
        }
    }
}
