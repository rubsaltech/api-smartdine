package com.rubsaltech.smartdine.pos.dto;

import com.rubsaltech.smartdine.pos.TableShape;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Layout fields are optional: a table without a position is placed in the first free spot of its hall. */
public record TableRequest(
        @NotBlank @Size(max = 50) String name,
        @NotNull @Positive @Max(50) Integer seats,
        UUID areaId,
        TableShape shape,
        @Min(0) Integer posX,
        @Min(0) Integer posY,
        @Min(1) @Max(8) Integer width,
        @Min(1) @Max(8) Integer height) {
}
