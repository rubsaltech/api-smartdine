package com.rubsaltech.smartdine.order;

/** SRS §256: NOT_FIRED -> PENDING -> PREPARING -> READY -> SERVED. */
public enum PreparationStatus {
    NOT_FIRED,
    PENDING,
    PREPARING,
    READY,
    SERVED;

    public boolean canTransitionTo(PreparationStatus target) {
        return switch (this) {
            case NOT_FIRED -> target == PENDING;
            case PENDING -> target == PREPARING;
            case PREPARING -> target == READY;
            case READY -> target == SERVED;
            case SERVED -> false;
        };
    }
}
