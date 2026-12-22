package com.rubsaltech.smartdine.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ProductRequest(
        @NotNull UUID categoryId,
        @NotBlank String name,
        Map<String, String> translations,
        String description,
        String imageUrl,
        List<String> allergens,
        @NotNull @Positive Long basePriceMinor,
        String currency,
        Integer sortOrder,
        String defaultStation,
        /** ITEM (default) or COMBO. */
        com.rubsaltech.smartdine.menu.ProductType productType,
        /** Tax rate in basis points (1000 = 10%), 0-100%. Null keeps the current one. */
        @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(10000) Integer taxRateBps,
        /** True: price includes tax; false: tax is added on top. Null keeps the current setting. */
        Boolean taxInclusive) {
}
