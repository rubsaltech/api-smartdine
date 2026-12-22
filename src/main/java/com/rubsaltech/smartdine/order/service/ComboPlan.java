package com.rubsaltech.smartdine.order.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.order.dto.OrderItemRequest.ComboSelectionRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Checks what a customer chose inside ONE combo against its slots and turns it into child lines.
 * Every slot must be filled with exactly its quantity, only from the products it offers.
 */
public final class ComboPlan {

    private ComboPlan() {
    }

    /** A slot as configured: name, how many to pick, and offered product -> upcharge per unit. */
    public record Slot(UUID id, String name, int quantity, Map<UUID, Long> upchargeByProduct) {}

    /** One chosen product (with its own options) for one combo. */
    public record Line(UUID slotId, String slotName, UUID productId, int quantity, long upchargeMinor,
                       List<UUID> modifierOptionIds) {}

    /** Same product with the same options is one line; different options stay separate lines. */
    private record PickKey(UUID productId, List<UUID> modifierOptionIds) {}

    public static List<Line> resolve(String comboName, List<Slot> slots, List<ComboSelectionRequest> selections) {
        if (slots.isEmpty()) {
            throw new BadRequestException("Combo '" + comboName + "' is not set up yet");
        }
        Map<UUID, Slot> byId = new LinkedHashMap<>();
        slots.forEach(s -> byId.put(s.id(), s));

        // slot -> (product, options) -> quantity, merging repeats ("Margherita" twice = 2 Margherita)
        Map<UUID, Map<PickKey, Integer>> chosen = new LinkedHashMap<>();
        for (ComboSelectionRequest sel : selections == null ? List.<ComboSelectionRequest>of() : selections) {
            Slot slot = byId.get(sel.slotId());
            if (slot == null) {
                throw new BadRequestException("That choice is not part of combo '" + comboName + "'");
            }
            if (!slot.upchargeByProduct().containsKey(sel.productId())) {
                throw new BadRequestException("That product can't be chosen for '" + slot.name() + "' in '" + comboName + "'");
            }
            if (sel.quantity() < 1) {
                throw new BadRequestException("Choose at least one of each selected product");
            }
            List<UUID> options = sel.modifierOptionIdsOrEmpty().stream().distinct().sorted().toList();
            chosen.computeIfAbsent(slot.id(), k -> new LinkedHashMap<>())
                    .merge(new PickKey(sel.productId(), options), sel.quantity(), Integer::sum);
        }

        List<Line> lines = new ArrayList<>();
        for (Slot slot : slots) {
            Map<PickKey, Integer> picks = chosen.getOrDefault(slot.id(), Map.of());
            int total = picks.values().stream().mapToInt(Integer::intValue).sum();
            if (total != slot.quantity()) {
                throw new BadRequestException("'" + comboName + "': choose " + slot.quantity() + " for '" + slot.name()
                        + "' (" + total + " chosen)");
            }
            picks.forEach((key, qty) -> lines.add(new Line(slot.id(), slot.name(), key.productId(), qty,
                    slot.upchargeByProduct().get(key.productId()), key.modifierOptionIds())));
        }
        return lines;
    }
}
