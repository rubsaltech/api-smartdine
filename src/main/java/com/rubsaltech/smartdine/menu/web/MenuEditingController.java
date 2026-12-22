package com.rubsaltech.smartdine.menu.web;

import com.rubsaltech.smartdine.menu.dto.CategoryResponse;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.CategoryUpdateRequest;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.ProductOverview;
import com.rubsaltech.smartdine.menu.dto.ProductRequest;
import com.rubsaltech.smartdine.menu.dto.ProductResponse;
import com.rubsaltech.smartdine.menu.service.MenuEditingService;
import com.rubsaltech.smartdine.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menu")
public class MenuEditingController {

    private final MenuEditingService menuEditingService;

    public MenuEditingController(MenuEditingService menuEditingService) {
        this.menuEditingService = menuEditingService;
    }

    @GetMapping("/products/overview")
    public List<ProductOverview> productOverview() {
        return menuEditingService.productOverview(CurrentUser.get().tenantId());
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(menuEditingService.updateProduct(id, request));
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable UUID id) {
        menuEditingService.deleteProduct(id);
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable UUID id, @Valid @RequestBody CategoryUpdateRequest request) {
        return CategoryResponse.from(menuEditingService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable UUID id) {
        menuEditingService.deleteCategory(id);
    }
}
