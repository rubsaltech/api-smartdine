package com.rubsaltech.smartdine.menu.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record CategoryRequest(@NotBlank String name, Map<String, String> translations, Integer sortOrder) {
}
