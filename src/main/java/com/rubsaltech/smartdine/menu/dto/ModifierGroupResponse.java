package com.rubsaltech.smartdine.menu.dto;

import com.rubsaltech.smartdine.menu.ModifierGroup;
import java.util.UUID;

public record ModifierGroupResponse(UUID id, String name, int minSelect, int maxSelect, boolean required, int sortOrder) {

    public static ModifierGroupResponse from(ModifierGroup g) {
        return new ModifierGroupResponse(g.getId(), g.getName(), g.getMinSelect(), g.getMaxSelect(), g.isRequired(),
                g.getSortOrder());
    }
}
