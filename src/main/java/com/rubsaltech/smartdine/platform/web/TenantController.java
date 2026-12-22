package com.rubsaltech.smartdine.platform.web;

import com.rubsaltech.smartdine.platform.dto.TenantOnboardingRequest;
import com.rubsaltech.smartdine.platform.dto.TenantResponse;
import com.rubsaltech.smartdine.platform.service.TenantService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantResponse onboard(@Valid @RequestBody TenantOnboardingRequest request) {
        return TenantResponse.from(tenantService.onboard(request));
    }

    @GetMapping
    public List<TenantResponse> list() {
        return tenantService.listAll().stream().map(TenantResponse::from).toList();
    }
}
