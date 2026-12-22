package com.rubsaltech.smartdine.menu.web;

import com.rubsaltech.smartdine.menu.SalesChannel;
import com.rubsaltech.smartdine.menu.dto.PublicMenuView;
import com.rubsaltech.smartdine.menu.service.PublicMenuService;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** POS-02/KSK-03/WEB-02: GET /branches/{id}/menu per the SRS API examples; no auth required. */
@RestController
public class PublicMenuController {

    private final PublicMenuService publicMenuService;

    public PublicMenuController(PublicMenuService publicMenuService) {
        this.publicMenuService = publicMenuService;
    }

    @GetMapping("/api/public/branches/{id}/menu")
    public PublicMenuView getMenu(@PathVariable UUID id,
                                   @RequestParam(defaultValue = "ONLINE") SalesChannel channel) {
        return publicMenuService.getMenu(id, channel);
    }
}
