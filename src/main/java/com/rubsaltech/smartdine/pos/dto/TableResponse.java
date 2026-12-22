package com.rubsaltech.smartdine.pos.dto;

import com.rubsaltech.smartdine.pos.RestaurantTable;
import com.rubsaltech.smartdine.pos.TableShape;
import com.rubsaltech.smartdine.pos.TableStatus;
import java.util.UUID;

public record TableResponse(UUID id, String name, int seats, TableStatus status, UUID areaId, TableShape shape,
                            int posX, int posY, int width, int height, int sortOrder, String reservationNote) {
    public static TableResponse from(RestaurantTable t) {
        return new TableResponse(t.getId(), t.getName(), t.getSeats(), t.getStatus(),
                t.getArea() != null ? t.getArea().getId() : null, t.getShape(), t.getPosX(), t.getPosY(),
                t.getWidth(), t.getHeight(), t.getSortOrder(), t.getReservationNote());
    }
}
