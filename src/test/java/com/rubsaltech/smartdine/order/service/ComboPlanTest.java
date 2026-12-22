package com.rubsaltech.smartdine.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.order.dto.OrderItemRequest.ComboSelectionRequest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ComboPlanTest {

    private final UUID pizzas = UUID.randomUUID();
    private final UUID drink = UUID.randomUUID();
    private final UUID margherita = UUID.randomUUID();
    private final UUID pepperoni = UUID.randomUUID();
    private final UUID coke = UUID.randomUUID();
    private final UUID beer = UUID.randomUUID();

    /** "2 Pizzas + 1 Drink": pick 2 pizzas, 1 drink; beer costs 1.00 extra. */
    private List<ComboPlan.Slot> slots() {
        return List.of(
                new ComboPlan.Slot(pizzas, "Pizzas", 2, Map.of(margherita, 0L, pepperoni, 0L)),
                new ComboPlan.Slot(drink, "Drink", 1, Map.of(coke, 0L, beer, 100L)));
    }

    private static ComboSelectionRequest sel(UUID slot, UUID product, int qty) {
        return new ComboSelectionRequest(slot, product, qty);
    }

    @Test
    void mixedChoicesAndUpcharge() {
        List<ComboPlan.Line> lines = ComboPlan.resolve("Duo", slots(),
                List.of(sel(pizzas, margherita, 1), sel(pizzas, pepperoni, 1), sel(drink, beer, 1)));
        assertThat(lines).hasSize(3);
        assertThat(lines).filteredOn(l -> l.productId().equals(beer)).singleElement()
                .satisfies(l -> assertThat(l.upchargeMinor()).isEqualTo(100L));
    }

    @Test
    void sameProductWithDifferentOptionsStaysSeparate() {
        UUID extraCheese = UUID.randomUUID();
        UUID noOlives = UUID.randomUUID();
        List<ComboPlan.Line> lines = ComboPlan.resolve("Duo", slots(), List.of(
                new ComboSelectionRequest(pizzas, margherita, 1, List.of(extraCheese, noOlives)),
                new ComboSelectionRequest(pizzas, margherita, 1, List.of()),
                sel(drink, coke, 1)));
        assertThat(lines).hasSize(3);
        assertThat(lines).filteredOn(l -> l.productId().equals(margherita))
                .extracting(ComboPlan.Line::modifierOptionIds)
                .containsExactlyInAnyOrder(List.of(), java.util.stream.Stream.of(extraCheese, noOlives).sorted().toList());
        // same options in a different order are the same line
        List<ComboPlan.Line> merged = ComboPlan.resolve("Duo", slots(), List.of(
                new ComboSelectionRequest(pizzas, margherita, 1, List.of(extraCheese, noOlives)),
                new ComboSelectionRequest(pizzas, margherita, 1, List.of(noOlives, extraCheese)),
                sel(drink, coke, 1)));
        assertThat(merged).hasSize(2);
        assertThat(merged.get(0).quantity()).isEqualTo(2);
    }

    @Test
    void repeatsAreMerged() {
        List<ComboPlan.Line> lines = ComboPlan.resolve("Duo", slots(),
                List.of(sel(pizzas, margherita, 1), sel(pizzas, margherita, 1), sel(drink, coke, 1)));
        assertThat(lines).hasSize(2);
        assertThat(lines.get(0).quantity()).isEqualTo(2);
    }

    @Test
    void slotMustBeFilledExactly() {
        assertThatThrownBy(() -> ComboPlan.resolve("Duo", slots(), List.of(sel(pizzas, margherita, 1), sel(drink, coke, 1))))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("choose 2 for 'Pizzas'");
        assertThatThrownBy(() -> ComboPlan.resolve("Duo", slots(), List.of(sel(pizzas, margherita, 3), sel(drink, coke, 1))))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ComboPlan.resolve("Duo", slots(), null)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void onlyOfferedProductsInTheirSlot() {
        assertThatThrownBy(() -> ComboPlan.resolve("Duo", slots(),
                List.of(sel(pizzas, coke, 2), sel(drink, coke, 1)))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ComboPlan.resolve("Duo", slots(),
                List.of(sel(UUID.randomUUID(), margherita, 2), sel(drink, coke, 1)))).isInstanceOf(BadRequestException.class);
    }
}
