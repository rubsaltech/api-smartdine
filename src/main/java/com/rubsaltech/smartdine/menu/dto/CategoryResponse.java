package com.rubsaltech.smartdine.menu.dto;

import com.rubsaltech.smartdine.menu.Category;
import java.util.UUID;

public record CategoryResponse(UUID id, String name, int sortOrder) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getSortOrder());
    }
}
