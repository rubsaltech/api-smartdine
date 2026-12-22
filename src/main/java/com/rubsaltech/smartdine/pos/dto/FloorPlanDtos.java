package com.rubsaltech.smartdine.pos.dto;

import com.rubsaltech.smartdine.pos.DiningArea;
import com.rubsaltech.smartdine.pos.TableShape;
import com.rubsaltech.smartdine.pos.TableStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class FloorPlanDtos {

    private FloorPlanDtos() {
    }

    public record AreaRequest(@NotBlank @Size(max = 80) String name, Integer sortOrder,
                              @Min(4) @Max(40) Integer gridWidth, @Min(4) @Max(40) Integer gridHeight) {}

    public record AreaResponse(UUID id, String name, int sortOrder, int gridWidth, int gridHeight, int tableCount) {
        public static AreaResponse from(DiningArea a, int tableCount) {
            return new AreaResponse(a.getId(), a.getName(), a.getSortOrder(), a.getGridWidth(), a.getGridHeight(), tableCount);
        }
    }

    /** Whole floor plan of a branch: halls plus every active table (areaId null = unplaced). */
    public record FloorPlanResponse(List<AreaResponse> areas, List<TableResponse> tables) {}

    public record LayoutItem(@NotNull UUID id, UUID areaId, @NotNull @Min(0) Integer posX, @NotNull @Min(0) Integer posY,
                             @NotNull @Min(1) @Max(8) Integer width, @NotNull @Min(1) @Max(8) Integer height,
                             TableShape shape) {}

    /** Saves the positions the floor plan editor ended with, in one go. */
    public record LayoutRequest(@NotNull @Valid List<LayoutItem> tables) {}

    /** POS: mark a table reserved (with a note such as "18:00") or free again. */
    public record TableStatusRequest(@NotNull TableStatus status, @Size(max = 100) String reservationNote) {}
}
