package com.rubsaltech.smartdine.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rubsaltech.smartdine.menu.modifier.InvalidModifierSelectionException;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierConfig;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierConfig.Group;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierConfig.Option;
import com.rubsaltech.smartdine.menu.modifier.ProductModifierConfig.Rule;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The pizza example: Add All excludes Sin Olivas and Sin Tomate; paid extras add to the price. */
class ProductModifierConfigTest {

    private final Option extraQueso = new Option(UUID.randomUUID(), "Extra Queso", 200);
    private final Option addAll = new Option(UUID.randomUUID(), "Add All", 400);
    private final Option sinOlivas = new Option(UUID.randomUUID(), "Sin Olivas", 0);
    private final Option sinTomate = new Option(UUID.randomUUID(), "Sin Tomate", 0);
    private final Option small = new Option(UUID.randomUUID(), "Small", 0);
    private final Option large = new Option(UUID.randomUUID(), "Large", 300);

    private final ProductModifierConfig pizza = new ProductModifierConfig(
            List.of(new Group(UUID.randomUUID(), "Size", 1, 1, true, List.of(small, large)),
                    new Group(UUID.randomUUID(), "Customize", 0, 4, false,
                            List.of(extraQueso, addAll, sinOlivas, sinTomate))),
            List.of(new Rule(ModifierRuleType.EXCLUDES, addAll.id(), sinOlivas.id()),
                    new Rule(ModifierRuleType.EXCLUDES, addAll.id(), sinTomate.id()),
                    new Rule(ModifierRuleType.REQUIRES, extraQueso.id(), large.id())));

    @Test
    void validSelectionReturnsOptionsWithPrices() {
        List<Option> chosen = pizza.validateSelection(List.of(large.id(), extraQueso.id(), addAll.id()));
        assertThat(chosen).extracting(Option::priceDeltaMinor).containsExactly(300L, 200L, 400L);
    }

    @Test
    void individualRemovalsCanBeCombined() {
        assertThat(pizza.problems(List.of(small.id(), sinOlivas.id(), sinTomate.id()))).isEmpty();
    }

    @Test
    void addAllExcludesRemovalsInEitherOrder() {
        assertThat(pizza.problems(List.of(small.id(), addAll.id(), sinOlivas.id())))
                .containsExactly("'Add All' cannot be combined with 'Sin Olivas'");
        assertThat(pizza.problems(List.of(small.id(), sinTomate.id(), addAll.id())))
                .containsExactly("'Add All' cannot be combined with 'Sin Tomate'");
    }

    @Test
    void requiresRuleNeedsItsTarget() {
        assertThat(pizza.problems(List.of(small.id(), extraQueso.id())))
                .containsExactly("'Extra Queso' requires 'Large'");
    }

    @Test
    void groupLimitsAreEnforced() {
        assertThat(pizza.problems(List.of(extraQueso.id(), large.id(), small.id())))
                .contains("'Size' needs exactly 1 selection(s)");
        assertThat(pizza.problems(List.of())).contains("'Size' needs exactly 1 selection(s)");
    }

    @Test
    void unknownOptionIsRejected() {
        assertThatThrownBy(() -> pizza.validateSelection(List.of(small.id(), UUID.randomUUID())))
                .isInstanceOf(InvalidModifierSelectionException.class)
                .hasMessageContaining("not available for this product");
    }

    @Test
    void duplicatesAreCountedOnce() {
        assertThat(pizza.validateSelection(List.of(small.id(), small.id()))).hasSize(1);
    }
}
