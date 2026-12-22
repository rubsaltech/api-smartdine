package com.rubsaltech.smartdine.menu.web;

import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.ModifierGroupUpdateRequest;
import com.rubsaltech.smartdine.menu.dto.MenuEditDtos.ModifierOptionUpdateRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ModifierGroupView;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ModifierRuleRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ModifierRuleView;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ProductModifierLinkRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierDtos.ProductModifierLinkView;
import com.rubsaltech.smartdine.menu.dto.ModifierGroupRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierGroupResponse;
import com.rubsaltech.smartdine.menu.dto.ModifierOptionRequest;
import com.rubsaltech.smartdine.menu.dto.ModifierOptionResponse;
import com.rubsaltech.smartdine.menu.service.ModifierService;
import com.rubsaltech.smartdine.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** BO-04: reusable modifier groups, their options, product links/overrides and selection rules (draft). */
@RestController
@RequestMapping("/api/menu")
public class ModifierController {

    private final ModifierService modifierService;

    public ModifierController(ModifierService modifierService) {
        this.modifierService = modifierService;
    }

    // groups

    @GetMapping("/modifier-groups")
    public List<ModifierGroupView> listGroups() {
        return modifierService.listGroups(CurrentUser.get().tenantId());
    }

    @GetMapping("/modifier-groups/{id}")
    public ModifierGroupView getGroup(@PathVariable UUID id) {
        return modifierService.getGroup(id);
    }

    @PostMapping("/modifier-groups")
    @ResponseStatus(HttpStatus.CREATED)
    public ModifierGroupResponse createGroup(@Valid @RequestBody ModifierGroupRequest request) {
        return ModifierGroupResponse.from(modifierService.createGroup(CurrentUser.get().tenantId(), request));
    }

    @PutMapping("/modifier-groups/{id}")
    public ModifierGroupResponse updateGroup(@PathVariable UUID id, @Valid @RequestBody ModifierGroupUpdateRequest request) {
        return ModifierGroupResponse.from(modifierService.updateGroup(id, request));
    }

    @DeleteMapping("/modifier-groups/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable UUID id) {
        modifierService.deleteGroup(id);
    }

    @GetMapping("/modifier-groups/{id}/products")
    public List<ProductModifierLinkView> productsOfGroup(@PathVariable UUID id) {
        return modifierService.linksForGroup(id);
    }

    // options

    @GetMapping("/modifier-options")
    public List<ModifierOptionResponse> listOptions(@RequestParam UUID modifierGroupId) {
        return modifierService.listOptions(modifierGroupId).stream().map(ModifierOptionResponse::from).toList();
    }

    @PostMapping("/modifier-options")
    @ResponseStatus(HttpStatus.CREATED)
    public ModifierOptionResponse createOption(@Valid @RequestBody ModifierOptionRequest request) {
        return ModifierOptionResponse.from(modifierService.createOption(request));
    }

    @PutMapping("/modifier-options/{id}")
    public ModifierOptionResponse updateOption(@PathVariable UUID id, @Valid @RequestBody ModifierOptionUpdateRequest request) {
        return ModifierOptionResponse.from(modifierService.updateOption(id, request));
    }

    @DeleteMapping("/modifier-options/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOption(@PathVariable UUID id) {
        modifierService.deleteOption(id);
    }

    // product links

    @GetMapping("/products/{productId}/modifier-groups")
    public List<ProductModifierLinkView> groupsOfProduct(@PathVariable UUID productId) {
        return modifierService.linksForProduct(productId);
    }

    /** Attach (or update the product-specific settings of) a group on a product. Body is optional. */
    @PutMapping("/products/{productId}/modifier-groups/{groupId}")
    public ProductModifierLinkView attach(@PathVariable UUID productId, @PathVariable UUID groupId,
                                          @Valid @RequestBody(required = false) ProductModifierLinkRequest request) {
        return modifierService.attach(productId, groupId, request);
    }

    @DeleteMapping("/products/{productId}/modifier-groups/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void detach(@PathVariable UUID productId, @PathVariable UUID groupId) {
        modifierService.detach(productId, groupId);
    }

    // rules

    @GetMapping("/modifier-rules")
    public List<ModifierRuleView> listRules(@RequestParam(required = false) UUID modifierGroupId,
                                            @RequestParam(required = false) UUID productId) {
        return modifierService.listRules(CurrentUser.get().tenantId(), modifierGroupId, productId);
    }

    @PostMapping("/modifier-rules")
    @ResponseStatus(HttpStatus.CREATED)
    public ModifierRuleView createRule(@Valid @RequestBody ModifierRuleRequest request) {
        return modifierService.createRule(request);
    }

    @DeleteMapping("/modifier-rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable UUID id) {
        modifierService.deleteRule(id);
    }
}
