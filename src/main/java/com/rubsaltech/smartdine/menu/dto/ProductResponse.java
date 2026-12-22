package com.rubsaltech.smartdine.menu.dto;

import com.rubsaltech.smartdine.menu.Product;
import java.util.UUID;

public record ProductResponse(
        UUID id, UUID categoryId, String name, String description,
        long basePriceMinor, String currency, String defaultStation, int sortOrder, String imageUrl,
        com.rubsaltech.smartdine.menu.ProductType productType, Integer taxRateBps, boolean taxInclusive) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getCategory().getId(), p.getName(), p.getDescription(),
                p.getBasePriceMinor(), p.getCurrency(), p.getDefaultStation(), p.getSortOrder(), p.getImageUrl(), p.getProductType(),
                p.getTaxRateBps(), p.isTaxInclusive());
    }
}
