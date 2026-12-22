package com.rubsaltech.smartdine.pos.web;

import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.AreaRequest;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.AreaResponse;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.FloorPlanResponse;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.LayoutRequest;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.TableStatusRequest;
import com.rubsaltech.smartdine.pos.dto.TableRequest;
import com.rubsaltech.smartdine.pos.dto.TableResponse;
import com.rubsaltech.smartdine.pos.service.FloorPlanService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** BO-06 floor plan (halls + tables) and the POS table status switch. */
@RestController
public class TableController {

    private final FloorPlanService floorPlanService;

    public TableController(FloorPlanService floorPlanService) {
        this.floorPlanService = floorPlanService;
    }

    @GetMapping("/api/branches/{branchId}/tables")
    public List<TableResponse> list(@PathVariable UUID branchId) {
        return floorPlanService.listForBranch(branchId).stream().map(TableResponse::from).toList();
    }

    @PostMapping("/api/branches/{branchId}/tables")
    @ResponseStatus(HttpStatus.CREATED)
    public TableResponse create(@PathVariable UUID branchId, @Valid @RequestBody TableRequest request) {
        return TableResponse.from(floorPlanService.createTable(branchId, request));
    }

    @PutMapping("/api/tables/{id}")
    public TableResponse update(@PathVariable UUID id, @Valid @RequestBody TableRequest request) {
        return TableResponse.from(floorPlanService.updateTable(id, request));
    }

    @DeleteMapping("/api/tables/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        floorPlanService.deleteTable(id);
    }

    @PatchMapping("/api/tables/{id}/status")
    public TableResponse status(@PathVariable UUID id, @Valid @RequestBody TableStatusRequest request) {
        return TableResponse.from(floorPlanService.updateStatus(id, request));
    }

    @GetMapping("/api/branches/{branchId}/floor-plan")
    public FloorPlanResponse floorPlan(@PathVariable UUID branchId) {
        return floorPlanService.floorPlan(branchId);
    }

    @PutMapping("/api/branches/{branchId}/floor-plan/layout")
    public FloorPlanResponse saveLayout(@PathVariable UUID branchId, @Valid @RequestBody LayoutRequest request) {
        floorPlanService.saveLayout(branchId, request);
        return floorPlanService.floorPlan(branchId);
    }

    @PostMapping("/api/branches/{branchId}/areas")
    @ResponseStatus(HttpStatus.CREATED)
    public AreaResponse createArea(@PathVariable UUID branchId, @Valid @RequestBody AreaRequest request) {
        return AreaResponse.from(floorPlanService.createArea(branchId, request), 0);
    }

    @PutMapping("/api/areas/{id}")
    public AreaResponse updateArea(@PathVariable UUID id, @Valid @RequestBody AreaRequest request) {
        return AreaResponse.from(floorPlanService.updateArea(id, request), 0);
    }

    @DeleteMapping("/api/areas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteArea(@PathVariable UUID id) {
        floorPlanService.deleteArea(id);
    }
}
