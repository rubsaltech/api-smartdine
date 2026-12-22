package com.rubsaltech.smartdine.inventory.web;

import com.rubsaltech.smartdine.inventory.StockMovementType;
import com.rubsaltech.smartdine.inventory.dto.IngredientRequest;
import com.rubsaltech.smartdine.inventory.dto.IngredientResponse;
import com.rubsaltech.smartdine.inventory.dto.StockLevelResponse;
import com.rubsaltech.smartdine.inventory.dto.StockMovementRequest;
import com.rubsaltech.smartdine.inventory.dto.StockMovementResponse;
import com.rubsaltech.smartdine.inventory.service.IngredientService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ingredients")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IngredientResponse create(@Valid @RequestBody IngredientRequest request) {
        return IngredientResponse.from(ingredientService.create(request));
    }

    @GetMapping
    public List<IngredientResponse> list() {
        return ingredientService.list().stream().map(IngredientResponse::from).toList();
    }

    @PutMapping("/{id}")
    public IngredientResponse update(@PathVariable UUID id, @Valid @RequestBody IngredientRequest request) {
        return IngredientResponse.from(ingredientService.update(id, request));
    }

    /** Stock levels; branchId omitted = summed over all branches. */
    @GetMapping("/stock")
    public List<StockLevelResponse> stock(@RequestParam(required = false) UUID branchId) {
        return ingredientService.stockLevels(branchId);
    }

    @PostMapping("/{id}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse recordMovement(@PathVariable UUID id, @Valid @RequestBody StockMovementRequest request) {
        return StockMovementResponse.from(ingredientService.recordMovement(id, request));
    }

    @GetMapping("/movements")
    public List<StockMovementResponse> movements(@RequestParam(required = false) UUID branchId,
                                                 @RequestParam(required = false) StockMovementType type) {
        return ingredientService.movements(branchId, type).stream().map(StockMovementResponse::from).toList();
    }
}
