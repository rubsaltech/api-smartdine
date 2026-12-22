package com.rubsaltech.smartdine.order.dto;

import com.rubsaltech.smartdine.order.DeliveryZone;
import java.util.List;
import java.util.UUID;

public record DeliveryZoneResponse(
        UUID id, String name, List<String> postalCodes, long feeMinor,
        long minimumOrderMinor, int etaMinutes, boolean active) {

    public static DeliveryZoneResponse from(DeliveryZone zone) {
        return new DeliveryZoneResponse(zone.getId(), zone.getName(), zone.getPostalCodes(), zone.getFeeMinor(),
                zone.getMinimumOrderMinor(), zone.getEtaMinutes(), zone.isActive());
    }
}
