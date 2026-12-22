package com.rubsaltech.smartdine.order.web;

import com.rubsaltech.smartdine.order.dto.DeliveryZoneRequest;
import com.rubsaltech.smartdine.order.dto.DeliveryZoneResponse;
import com.rubsaltech.smartdine.order.service.DeliveryZoneService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/branches/{branchId}/delivery-zones")
public class DeliveryZoneController {

    private final DeliveryZoneService deliveryZoneService;

    public DeliveryZoneController(DeliveryZoneService deliveryZoneService) {
        this.deliveryZoneService = deliveryZoneService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryZoneResponse create(@PathVariable UUID branchId, @Valid @RequestBody DeliveryZoneRequest request) {
        return DeliveryZoneResponse.from(deliveryZoneService.create(branchId, request));
    }

    @PutMapping("/{zoneId}")
    public DeliveryZoneResponse update(@PathVariable UUID branchId, @PathVariable UUID zoneId,
                                        @Valid @RequestBody DeliveryZoneRequest request) {
        return DeliveryZoneResponse.from(deliveryZoneService.update(zoneId, request));
    }

    @GetMapping
    public List<DeliveryZoneResponse> list(@PathVariable UUID branchId) {
        return deliveryZoneService.listForBranch(branchId).stream().map(DeliveryZoneResponse::from).toList();
    }
}
