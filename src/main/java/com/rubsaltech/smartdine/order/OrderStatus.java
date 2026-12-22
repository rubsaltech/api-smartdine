package com.rubsaltech.smartdine.order;

import java.util.EnumSet;
import java.util.Set;

/** SRS §256: OPEN / PENDING_ACCEPTANCE -> CONFIRMED or REJECTED -> COMPLETED or CANCELLED. */
public enum OrderStatus {
    OPEN,
    PENDING_ACCEPTANCE,
    CONFIRMED,
    REJECTED,
    COMPLETED,
    CANCELLED;

    private static final Set<OrderStatus> TERMINAL = EnumSet.of(REJECTED, COMPLETED, CANCELLED);

    public boolean isTerminal() {
        return TERMINAL.contains(this);
    }

    public boolean canTransitionTo(OrderStatus target) {
        return switch (this) {
            case OPEN -> target == CONFIRMED || target == CANCELLED;
            case PENDING_ACCEPTANCE -> target == CONFIRMED || target == REJECTED;
            case CONFIRMED -> target == COMPLETED || target == CANCELLED;
            case REJECTED, COMPLETED, CANCELLED -> false;
        };
    }
}
