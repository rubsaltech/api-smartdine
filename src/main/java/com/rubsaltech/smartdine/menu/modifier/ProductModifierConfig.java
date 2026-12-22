package com.rubsaltech.smartdine.menu.modifier;

import com.rubsaltech.smartdine.menu.ModifierRuleType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The effective modifier setup of one product: its attached groups with product overrides applied
 * (limits, option prices, disabled options) and every selection rule that applies to it. Pure data
 * plus the selection check, so the order engine, publish validation and tests share one rule set.
 */
public record ProductModifierConfig(List<Group> groups, List<Rule> rules) {

    public record Option(UUID id, String name, long priceDeltaMinor) {}

    public record Group(UUID id, String name, int minSelect, int maxSelect, boolean required, List<Option> options) {}

    public record Rule(ModifierRuleType type, UUID optionId, UUID targetOptionId) {}

    public static ProductModifierConfig empty() {
        return new ProductModifierConfig(List.of(), List.of());
    }

    public Map<UUID, Option> optionsById() {
        Map<UUID, Option> map = new HashMap<>();
        groups.forEach(g -> g.options().forEach(o -> map.put(o.id(), o)));
        return map;
    }

    /** Checks a customer's selection; returns the selected options in a stable order, deduplicated. */
    public List<Option> validateSelection(Collection<UUID> selectedOptionIds) {
        List<String> errors = problems(selectedOptionIds);
        if (!errors.isEmpty()) {
            throw new InvalidModifierSelectionException(errors);
        }
        Set<UUID> selected = new LinkedHashSet<>(selectedOptionIds);
        Map<UUID, Option> byId = optionsById();
        return selected.stream().map(byId::get).toList();
    }

    /** Every problem with the selection, in a human-readable form (empty = valid). */
    public List<String> problems(Collection<UUID> selectedOptionIds) {
        Set<UUID> selected = new LinkedHashSet<>(selectedOptionIds);
        Map<UUID, Option> byId = optionsById();
        List<String> errors = new ArrayList<>();

        for (UUID id : selected) {
            if (!byId.containsKey(id)) {
                errors.add("A selected modifier is not available for this product");
                return errors;
            }
        }

        for (Group group : groups) {
            long count = group.options().stream().filter(o -> selected.contains(o.id())).count();
            if (count < group.minSelect() || count > group.maxSelect()) {
                errors.add(group.minSelect() == group.maxSelect()
                        ? "'" + group.name() + "' needs exactly " + group.minSelect() + " selection(s)"
                        : "'" + group.name() + "' needs between " + group.minSelect() + " and "
                                + group.maxSelect() + " selections");
            }
        }

        for (Rule rule : rules) {
            boolean hasOption = selected.contains(rule.optionId());
            boolean hasTarget = selected.contains(rule.targetOptionId());
            String a = byId.containsKey(rule.optionId()) ? byId.get(rule.optionId()).name() : "?";
            String b = byId.containsKey(rule.targetOptionId()) ? byId.get(rule.targetOptionId()).name() : "?";
            if (rule.type() == ModifierRuleType.EXCLUDES && hasOption && hasTarget) {
                errors.add("'" + a + "' cannot be combined with '" + b + "'");
            } else if (rule.type() == ModifierRuleType.REQUIRES && hasOption && !hasTarget) {
                errors.add("'" + a + "' requires '" + b + "'");
            }
        }
        return errors;
    }
}
