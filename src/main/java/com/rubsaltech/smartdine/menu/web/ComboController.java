package com.rubsaltech.smartdine.menu.web;

import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboRequest;
import com.rubsaltech.smartdine.menu.dto.ComboDtos.ComboView;
import com.rubsaltech.smartdine.menu.service.ComboService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menu/products/{productId}/combo")
public class ComboController {

    private final ComboService comboService;

    public ComboController(ComboService comboService) {
        this.comboService = comboService;
    }

    @GetMapping
    public ComboView get(@PathVariable UUID productId) {
        return comboService.get(productId);
    }

    @PutMapping
    public ComboView replace(@PathVariable UUID productId, @Valid @RequestBody ComboRequest request) {
        return comboService.replace(productId, request);
    }
}
