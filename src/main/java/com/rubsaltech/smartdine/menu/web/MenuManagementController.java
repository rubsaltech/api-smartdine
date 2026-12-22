package com.rubsaltech.smartdine.menu.web;

import com.rubsaltech.smartdine.menu.dto.CategoryRequest;
import com.rubsaltech.smartdine.menu.dto.CategoryResponse;
import com.rubsaltech.smartdine.menu.dto.ProductBranchSettingRequest;
import com.rubsaltech.smartdine.menu.dto.ProductRequest;
import com.rubsaltech.smartdine.menu.dto.ProductResponse;
import com.rubsaltech.smartdine.menu.service.MenuCatalogService;
import com.rubsaltech.smartdine.menu.service.MenuVersionService;
import com.rubsaltech.smartdine.menu.service.ProductBranchSettingService;
import com.rubsaltech.smartdine.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** BO-03/BO-04/BO-05: catalog authoring against the current draft, plus live per-branch pricing. */
@RestController
@RequestMapping("/api/menu")
public class MenuManagementController {

    private final MenuVersionService menuVersionService;
    private final MenuCatalogService menuCatalogService;
    private final ProductBranchSettingService productBranchSettingService;

    public MenuManagementController(MenuVersionService menuVersionService, MenuCatalogService menuCatalogService,
                                      ProductBranchSettingService productBranchSettingService) {
        this.menuVersionService = menuVersionService;
        this.menuCatalogService = menuCatalogService;
        this.productBranchSettingService = productBranchSettingService;
    }

    @PostMapping("/draft/publish")
    public void publish() {
        UUID tenantId = CurrentUser.get().tenantId();
        UUID draftId = menuVersionService.getOrCreateDraft(tenantId).getId();
        menuVersionService.publish(tenantId, draftId);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        UUID tenantId = CurrentUser.get().tenantId();
        return CategoryResponse.from(menuCatalogService.createCategory(tenantId, request));
    }

    @GetMapping("/categories")
    public List<CategoryResponse> listCategories() {
        UUID tenantId = CurrentUser.get().tenantId();
        return menuCatalogService.listDraftCategories(tenantId).stream().map(CategoryResponse::from).toList();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(menuCatalogService.createProduct(request));
    }

    @GetMapping("/products")
    public List<ProductResponse> listProducts() {
        UUID tenantId = CurrentUser.get().tenantId();
        return menuCatalogService.listDraftProducts(tenantId).stream().map(ProductResponse::from).toList();
    }

    @PutMapping("/branch-settings")
    public UUID upsertBranchSetting(@Valid @RequestBody ProductBranchSettingRequest request) {
        return productBranchSettingService.upsert(request).getId();
    }
}
