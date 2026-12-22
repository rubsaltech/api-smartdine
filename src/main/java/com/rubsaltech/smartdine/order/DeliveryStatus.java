package com.rubsaltech.smartdine.order;

/** SRS §256: PENDING -> OUT_FOR_DELIVERY -> DELIVERED or FAILED. */
public enum DeliveryStatus {
    PENDING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED;

    public boolean canTransitionTo(DeliveryStatus target) {
        return switch (this) {
            case PENDING -> target == OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY -> target == DELIVERED || target == FAILED;
            case DELIVERED, FAILED -> false;
        };
    }
}
