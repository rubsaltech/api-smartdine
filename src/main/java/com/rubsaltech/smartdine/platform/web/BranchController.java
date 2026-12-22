package com.rubsaltech.smartdine.platform.web;

import com.rubsaltech.smartdine.platform.BranchStatus;
import com.rubsaltech.smartdine.platform.dto.BranchRequest;
import com.rubsaltech.smartdine.platform.dto.BranchResponse;
import com.rubsaltech.smartdine.platform.service.BranchService;
import com.rubsaltech.smartdine.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse create(@Valid @RequestBody BranchRequest request) {
        return BranchResponse.from(branchService.create(request));
    }

    @GetMapping
    public List<BranchResponse> list() {
        UUID tenantId = CurrentUser.get().tenantId();
        return branchService.listForCurrentTenant(tenantId).stream().map(BranchResponse::from).toList();
    }

    @GetMapping("/{id}")
    public BranchResponse get(@PathVariable UUID id) {
        return BranchResponse.from(branchService.get(id));
    }

    @PutMapping("/{id}")
    public BranchResponse update(@PathVariable UUID id, @Valid @RequestBody BranchRequest request) {
        return BranchResponse.from(branchService.update(id, request));
    }

    @GetMapping("/{id}/online-settings")
    public Map<String, Object> onlineSettings(@PathVariable UUID id) {
        return branchService.onlineSettings(id);
    }

    @PutMapping("/{id}/online-settings")
    public Map<String, Object> updateOnlineSettings(@PathVariable UUID id, @RequestBody Map<String, Object> settings) {
        return branchService.updateOnlineSettings(id, settings);
    }

    @PatchMapping("/{id}/status")
    public BranchResponse updateStatus(@PathVariable UUID id, @RequestParam BranchStatus status) {
        return BranchResponse.from(branchService.updateStatus(id, status));
    }
}
