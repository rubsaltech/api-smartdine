package com.rubsaltech.smartdine.pos.web;

import com.rubsaltech.smartdine.pos.dto.ShiftCloseRequest;
import com.rubsaltech.smartdine.pos.dto.ShiftOpenRequest;
import com.rubsaltech.smartdine.pos.dto.ShiftResponse;
import com.rubsaltech.smartdine.pos.service.ShiftService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    public ShiftResponse open(@Valid @RequestBody ShiftOpenRequest request) {
        return ShiftResponse.from(shiftService.open(request));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    public ShiftResponse close(@PathVariable UUID id, @Valid @RequestBody ShiftCloseRequest request) {
        return ShiftResponse.from(shiftService.close(id, request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    public ShiftResponse get(@PathVariable UUID id) {
        return ShiftResponse.from(shiftService.get(id));
    }

    /** BO: shift history for a branch, newest first. */
    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER','OWNER')")
    public java.util.List<ShiftResponse> list(@RequestParam UUID branchId) {
        return shiftService.listForBranch(branchId).stream().map(ShiftResponse::from).toList();
    }

    @GetMapping("/current")
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    public ShiftResponse current(@RequestParam UUID registerDeviceId) {
        return ShiftResponse.from(shiftService.getOpenForRegister(registerDeviceId));
    }

    /** POS screen 12: drawer + today's sales. */
    @GetMapping("/{id}/summary")
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    public com.rubsaltech.smartdine.pos.dto.ShiftSummaryDtos.ShiftSummary summary(@PathVariable UUID id) {
        return shiftService.summary(id);
    }

    /** POS: Add Cash In / Remove Cash. */
    @org.springframework.web.bind.annotation.PostMapping("/{id}/cash-movements")
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public com.rubsaltech.smartdine.pos.dto.ShiftSummaryDtos.CashMovementView addCashMovement(
            @PathVariable UUID id,
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody
            com.rubsaltech.smartdine.pos.dto.ShiftSummaryDtos.CashMovementRequest request) {
        return shiftService.addCashMovement(id, request);
    }
}
