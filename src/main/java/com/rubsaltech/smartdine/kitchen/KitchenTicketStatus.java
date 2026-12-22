package com.rubsaltech.smartdine.kitchen;

public enum KitchenTicketStatus {
    PENDING,
    PREPARING,
    READY,
    SERVED,
    CANCELLED;

    public boolean canTransitionTo(KitchenTicketStatus target) {
        return switch (this) {
            case PENDING -> target == PREPARING || target == CANCELLED;
            case PREPARING -> target == READY || target == CANCELLED;
            case READY -> target == SERVED;
            case SERVED, CANCELLED -> false;
        };
    }
}
