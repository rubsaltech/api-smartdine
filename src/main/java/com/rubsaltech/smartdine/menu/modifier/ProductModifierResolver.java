package com.rubsaltech.smartdine.menu.modifier;

import com.rubsaltech.smartdine.menu.ModifierOption;
import com.rubsaltech.smartdine.menu.ModifierRule;
import com.rubsaltech.smartdine.menu.ProductModifierGroup;
import com.rubsaltech.smartdine.menu.ProductModifierOptionOverride;
import com.rubsaltech.smartdine.menu.repository.ModifierOptionRepository;
import com.rubsaltech.smartdine.menu.repository.ModifierRuleRepository;
import com.rubsaltech.smartdine.menu.repository.ProductModifierGroupRepository;
import com.rubsaltech.smartdine.menu.repository.ProductModifierOptionOverrideRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds a product's {@link ProductModifierConfig}: attached groups in the product's order, the
 * group defaults overlaid with product overrides, disabled options removed, and the rules that
 * apply (group-level rules plus this product's own). A rule whose either side isn't offered on
 * this product is dropped - it could never fire and would only confuse clients.
 */
@Component
public class ProductModifierResolver {

    private final ProductModifierGroupRepository linkRepository;
    private final ModifierOptionRepository optionRepository;
    private final ProductModifierOptionOverrideRepository overrideRepository;
    private final ModifierRuleRepository ruleRepository;

    public ProductModifierResolver(ProductModifierGroupRepository linkRepository, ModifierOptionRepository optionRepository,
                                   ProductModifierOptionOverrideRepository overrideRepository,
                                   ModifierRuleRepository ruleRepository) {
        this.linkRepository = linkRepository;
        this.optionRepository = optionRepository;
        this.overrideRepository = overrideRepository;
        this.ruleRepository = ruleRepository;
    }

    @Transactional(readOnly = true)
    public ProductModifierConfig resolve(UUID productId) {
        List<ProductModifierGroup> links = linkRepository.findAllByProductIdOrderBySortOrder(productId);
        if (links.isEmpty()) {
            return ProductModifierConfig.empty();
        }

        List<ProductModifierConfig.Group> groups = new ArrayList<>();
        Set<UUID> offered = new HashSet<>();
        for (ProductModifierGroup link : links) {
            Map<UUID, ProductModifierOptionOverride> overrides = overrideRepository
                    .findAllByProductModifierGroupId(link.getId()).stream()
                    .collect(Collectors.toMap(o -> o.getModifierOption().getId(), Function.identity()));

            List<ProductModifierConfig.Option> options = new ArrayList<>();
            for (ModifierOption option : optionRepository.findAllByModifierGroupIdOrderBySortOrder(link.getModifierGroup().getId())) {
                ProductModifierOptionOverride override = overrides.get(option.getId());
                if (override != null && !override.isEnabled()) {
                    continue;
                }
                long price = override != null && override.getPriceDeltaMinor() != null
                        ? override.getPriceDeltaMinor() : option.getPriceDeltaMinor();
                options.add(new ProductModifierConfig.Option(option.getId(), option.getName(), price));
                offered.add(option.getId());
            }

            boolean required = link.effectiveRequired();
            int min = required ? Math.max(1, link.effectiveMinSelect()) : link.effectiveMinSelect();
            int max = Math.max(min, link.effectiveMaxSelect());
            groups.add(new ProductModifierConfig.Group(link.getModifierGroup().getId(), link.getModifierGroup().getName(),
                    min, max, required, List.copyOf(options)));
        }

        List<ProductModifierConfig.Rule> rules = offered.isEmpty() ? List.of() : ruleRepository.findAllTouchingOptions(offered).stream()
                .filter(r -> r.getProduct() == null || r.getProduct().getId().equals(productId))
                .filter(r -> offered.contains(r.getOption().getId()) && offered.contains(r.getTargetOption().getId()))
                .map(ProductModifierResolver::toRule)
                .distinct()
                .toList();

        return new ProductModifierConfig(List.copyOf(groups), rules);
    }

    private static ProductModifierConfig.Rule toRule(ModifierRule r) {
        return new ProductModifierConfig.Rule(r.getRuleType(), r.getOption().getId(), r.getTargetOption().getId());
    }
}
