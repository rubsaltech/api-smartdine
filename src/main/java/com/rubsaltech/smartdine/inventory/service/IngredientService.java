package com.rubsaltech.smartdine.inventory.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.inventory.Ingredient;
import com.rubsaltech.smartdine.inventory.StockMovement;
import com.rubsaltech.smartdine.inventory.StockMovementType;
import com.rubsaltech.smartdine.inventory.dto.IngredientRequest;
import com.rubsaltech.smartdine.inventory.dto.StockLevelResponse;
import com.rubsaltech.smartdine.inventory.dto.StockMovementRequest;
import com.rubsaltech.smartdine.inventory.repository.IngredientRepository;
import com.rubsaltech.smartdine.inventory.repository.StockMovementRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.service.BranchService;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-07/08: ingredient catalog plus a signed stock ledger per branch (receipts, wastage, adjustments). */
@Service
public class IngredientService {

    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository stockMovementRepository;
    private final BranchRepository branchRepository;
    private final AppUserRepository appUserRepository;

    public IngredientService(IngredientRepository ingredientRepository, StockMovementRepository stockMovementRepository,
                             BranchRepository branchRepository, AppUserRepository appUserRepository) {
        this.ingredientRepository = ingredientRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.branchRepository = branchRepository;
        this.appUserRepository = appUserRepository;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Ingredient create(IngredientRequest request) {
        Ingredient ingredient = new Ingredient();
        apply(ingredient, request);
        return ingredientRepository.save(ingredient);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public Ingredient update(UUID id, IngredientRequest request) {
        Ingredient ingredient = get(id);
        apply(ingredient, request);
        return ingredientRepository.save(ingredient);
    }

    @Transactional(readOnly = true)
    public List<Ingredient> list() {
        return ingredientRepository.findAll().stream()
                .sorted(Comparator.comparing(i -> i.getName().toLowerCase()))
                .toList();
    }

    /** Stock per ingredient for one branch, or summed over all branches when branchId is null. */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','CHEF')")
    @Transactional(readOnly = true)
    public List<StockLevelResponse> stockLevels(UUID branchId) {
        branchId = scope(branchId);
        List<Object[]> sums = branchId != null
                ? stockMovementRepository.sumByIngredientForBranch(branchId)
                : stockMovementRepository.sumByIngredient();
        Map<UUID, BigDecimal> stock = new HashMap<>();
        for (Object[] row : sums) {
            stock.put((UUID) row[0], row[1] != null ? (BigDecimal) row[1] : BigDecimal.ZERO);
        }
        return list().stream().map(i -> {
            BigDecimal current = stock.getOrDefault(i.getId(), BigDecimal.ZERO);
            String status = current.signum() <= 0 ? "OUT"
                    : current.compareTo(i.getReorderLevel()) <= 0 ? "LOW" : "OK";
            return new StockLevelResponse(i.getId(), i.getName(), i.getUnit(), current, i.getReorderLevel(),
                    i.getCostPerUnitMinor(), i.isActive(), status);
        }).toList();
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER','CHEF')")
    @Transactional
    public StockMovement recordMovement(UUID ingredientId, StockMovementRequest request) {
        BranchService.requireBranchScope(request.branchId());
        Ingredient ingredient = get(ingredientId);
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new NotFoundException("Branch not found"));

        BigDecimal qty = request.quantity();
        BigDecimal signed = switch (request.type()) {
            case PURCHASE -> {
                if (qty.signum() <= 0) {
                    throw new BadRequestException("Received quantity must be greater than zero");
                }
                yield qty;
            }
            case WASTAGE -> {
                if (qty.signum() <= 0) {
                    throw new BadRequestException("Wasted quantity must be greater than zero");
                }
                yield qty.negate();
            }
            case ADJUSTMENT -> {
                if (qty.signum() == 0) {
                    throw new BadRequestException("Adjustment cannot be zero");
                }
                yield qty;
            }
            default -> throw new BadRequestException("Only PURCHASE, WASTAGE or ADJUSTMENT can be recorded here");
        };

        StockMovement movement = new StockMovement();
        movement.setBranch(branch);
        movement.setIngredient(ingredient);
        movement.setMovementType(request.type());
        movement.setQuantity(signed);
        movement.setReason(request.reason() == null || request.reason().isBlank() ? null : request.reason().trim());
        movement.setReferenceType("MANUAL");
        appUserRepository.findById(CurrentUser.get().userId()).ifPresent(movement::setCreatedBy);
        return stockMovementRepository.save(movement);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER','CHEF')")
    @Transactional(readOnly = true)
    public List<StockMovement> movements(UUID branchId, StockMovementType type) {
        branchId = scope(branchId);
        PageRequest page = PageRequest.of(0, 300);
        List<StockMovement> rows = branchId != null
                ? stockMovementRepository.findAllByBranchIdOrderByCreatedAtDesc(branchId, page)
                : stockMovementRepository.findAllByOrderByCreatedAtDesc(page);
        return rows.stream().filter(m -> type == null || m.getMovementType() == type).toList();
    }

    private Ingredient get(UUID id) {
        return ingredientRepository.findById(id).orElseThrow(() -> new NotFoundException("Ingredient not found"));
    }

    private static void apply(Ingredient ingredient, IngredientRequest request) {
        ingredient.setName(request.name().trim());
        ingredient.setUnit(request.unit().trim());
        if (request.reorderLevel() != null) {
            ingredient.setReorderLevel(request.reorderLevel());
        }
        ingredient.setCostPerUnitMinor(request.costPerUnitMinor());
        if (request.active() != null) {
            ingredient.setActive(request.active());
        }
    }

    private static UUID scope(UUID requested) {
        UUID scoped = CurrentUser.get().branchId();
        if (scoped == null) {
            return requested;
        }
        BranchService.requireBranchScope(requested != null ? requested : scoped);
        return scoped;
    }
}
