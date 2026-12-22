package com.rubsaltech.smartdine.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** A reusable group; {@code productIds} optionally attaches it to products right away. */
public record ModifierGroupRequest(
        @NotBlank @Size(max = 200) String name,
        @PositiveOrZero int minSelect,
        @PositiveOrZero int maxSelect,
        boolean required,
        Integer sortOrder,
        List<UUID> productIds) {
}
