package com.rubsaltech.smartdine.menu.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.menu.ComboSlot;
import com.rubsaltech.smartdine.menu.ComboSlotOption;
import com.rubsaltech.smartdine.menu.MenuVersion;
import com.rubsaltech.smartdine.menu.MenuVersionStatus;
import com.rubsaltech.smartdine.menu.Product;
import com.rubsaltech.smartdine.menu.ProductType;
import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboOptionRequest;
import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboOptionView;
import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboRequest;
import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboSlotRequest;
import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboSlotView;
import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboView;
import com.rubsaltech.smartdine.menu.repository.ComboSlotOptionRepository;
import com.rubsaltech.smartdine.menu.repository.ComboSlotRepository;
import com.rubsaltech.smartdine.menu.repository.ProductRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Combos ("2 Pizzas + 1 Coke", "Menú Durum"): what each slot may contain, edited on the draft menu. */
@Service
public class ComboService {

    private final ComboSlotRepository slotRepository;
    private final ComboSlotOptionRepository optionRepository;
    private final ProductRepository productRepository;

    public ComboService(ComboSlotRepository slotRepository, ComboSlotOptionRepository optionRepository,
                        ProductRepository productRepository) {
        this.slotRepository = slotRepository;
        this.optionRepository = optionRepository;
        this.productRepository = productRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public ComboView get(UUID comboProductId) {
        Product combo = productRepository.findById(comboProductId).orElseThrow(() -> new NotFoundException("Product not found"));
        return view(combo);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public ComboView replace(UUID comboProductId, ComboRequest request) {
        Product combo = productRepository.findById(comboProductId).orElseThrow(() -> new NotFoundException("Product not found"));
        requireDraft(combo.getMenuVersion());
        if (!combo.isCombo()) {
            throw new BadRequestException("'" + combo.getName() + "' is not a combo - set its type to Combo first");
        }

        Set<String> slotNames = new HashSet<>();
        for (ComboSlotRequest slot : request.slots()) {
            if (!slotNames.add(slot.name().trim().toLowerCase())) {
                throw new BadRequestException("Two parts of the combo are both called '" + slot.name().trim() + "'");
            }
            Set<UUID> seen = new HashSet<>();
            for (ComboOptionRequest option : slot.options()) {
                if (!seen.add(option.productId())) {
                    throw new BadRequestException("A product is listed twice in '" + slot.name().trim() + "'");
                }
                Product p = productRepository.findById(option.productId())
                        .orElseThrow(() -> new NotFoundException("Product in '" + slot.name().trim() + "' not found"));
                if (!p.getMenuVersion().getId().equals(combo.getMenuVersion().getId())) {
                    throw new BadRequestException("'" + p.getName() + "' is not on the draft menu - reload and try again");
                }
                if (p.isCombo()) {
                    throw new BadRequestException("'" + p.getName() + "' is itself a combo - a combo can only contain items");
                }
            }
        }

        deleteSlots(comboProductId);
        int slotOrder = 0;
        for (ComboSlotRequest s : request.slots()) {
            ComboSlot slot = new ComboSlot();
            slot.setMenuVersion(combo.getMenuVersion());
            slot.setComboProduct(combo);
            slot.setName(s.name().trim());
            slot.setQuantity(s.quantity());
            slot.setSortOrder(slotOrder++);
            slot = slotRepository.save(slot);
            int optionOrder = 0;
            for (ComboOptionRequest o : s.options()) {
                ComboSlotOption option = new ComboSlotOption();
                option.setSlot(slot);
                option.setProduct(productRepository.getReferenceById(o.productId()));
                option.setUpchargeMinor(o.upchargeMinor() != null ? o.upchargeMinor() : 0L);
                option.setSortOrder(optionOrder++);
                optionRepository.save(option);
            }
        }
        slotRepository.flush();
        return view(combo);
    }

    /** Called when a product changes type or is deleted. */
    @Transactional
    public void onTypeChange(Product product, ProductType newType) {
        if (newType == ProductType.COMBO && !product.isCombo()) {
            List<String> combos = combosContaining(product.getId());
            if (!combos.isEmpty()) {
                throw new ConflictException("'" + product.getName() + "' is part of " + String.join(", ", combos)
                        + " - a combo can't contain another combo. Remove it there first");
            }
        }
        if (newType == ProductType.ITEM && product.isCombo()) {
            deleteSlots(product.getId());
        }
    }

    @Transactional
    public void beforeDelete(Product product) {
        List<String> combos = combosContaining(product.getId());
        if (!combos.isEmpty()) {
            throw new ConflictException("'" + product.getName() + "' is part of " + String.join(", ", combos)
                    + " - remove it from the combo first");
        }
        deleteSlots(product.getId());
    }

    public List<String> combosContaining(UUID productId) {
        return optionRepository.findAllByProductId(productId).stream()
                .map(o -> "combo '" + o.getSlot().getComboProduct().getName() + "'").distinct().toList();
    }

    /** Copies slots and options into a new draft, pointing at the copied products. */
    @Transactional
    public void cloneInto(MenuVersion source, MenuVersion target, Map<UUID, Product> productMap) {
        for (ComboSlot original : slotRepository.findAllByMenuVersionId(source.getId())) {
            ComboSlot copy = new ComboSlot();
            copy.setMenuVersion(target);
            copy.setComboProduct(productMap.get(original.getComboProduct().getId()));
            copy.setName(original.getName());
            copy.setQuantity(original.getQuantity());
            copy.setSortOrder(original.getSortOrder());
            ComboSlot saved = slotRepository.save(copy);
            for (ComboSlotOption o : optionRepository.findAllBySlotIdOrderBySortOrderAsc(original.getId())) {
                ComboSlotOption oc = new ComboSlotOption();
                oc.setSlot(saved);
                oc.setProduct(productMap.get(o.getProduct().getId()));
                oc.setUpchargeMinor(o.getUpchargeMinor());
                oc.setSortOrder(o.getSortOrder());
                optionRepository.save(oc);
            }
        }
    }

    /** Publish check: every combo needs at least one part, and every part at least one product. */
    public void validateForPublish(List<Product> products) {
        for (Product p : products) {
            if (!p.isCombo()) {
                continue;
            }
            List<ComboSlot> slots = slotRepository.findAllByComboProductIdOrderBySortOrderAsc(p.getId());
            if (slots.isEmpty()) {
                throw new ConflictException("Combo '" + p.getName() + "' has no products yet - add what it contains");
            }
            for (ComboSlot s : slots) {
                if (optionRepository.findAllBySlotIdOrderBySortOrderAsc(s.getId()).isEmpty()) {
                    throw new ConflictException("Combo '" + p.getName() + "': '" + s.getName() + "' has no products to choose from");
                }
            }
        }
    }

    public int slotCount(UUID productId) {
        return slotRepository.findAllByComboProductIdOrderBySortOrderAsc(productId).size();
    }

    private ComboView view(Product combo) {
        List<ComboSlotView> slots = new ArrayList<>();
        for (ComboSlot s : slotRepository.findAllByComboProductIdOrderBySortOrderAsc(combo.getId())) {
            List<ComboOptionView> options = optionRepository.findAllBySlotIdOrderBySortOrderAsc(s.getId()).stream()
                    .map(o -> new ComboOptionView(o.getId(), o.getProduct().getId(), o.getProduct().getName(),
                            o.getProduct().getBasePriceMinor(), o.getUpchargeMinor()))
                    .toList();
            slots.add(new ComboSlotView(s.getId(), s.getName(), s.getQuantity(), options));
        }
        return new ComboView(combo.getId(), combo.getName(), slots);
    }

    private void deleteSlots(UUID comboProductId) {
        for (ComboSlot s : slotRepository.findAllByComboProductIdOrderBySortOrderAsc(comboProductId)) {
            optionRepository.deleteAll(optionRepository.findAllBySlotIdOrderBySortOrderAsc(s.getId()));
            slotRepository.delete(s);
        }
        slotRepository.flush();
    }

    private static void requireDraft(MenuVersion version) {
        if (version.getStatus() != MenuVersionStatus.DRAFT) {
            throw new ConflictException("This item belongs to a published menu - reload the page to edit the draft");
        }
    }
}
