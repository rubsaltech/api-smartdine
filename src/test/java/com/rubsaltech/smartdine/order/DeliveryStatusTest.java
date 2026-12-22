package com.rubsaltech.smartdine.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DeliveryStatusTest {

    @Test
    void pendingMovesOnlyToOutForDelivery() {
        assertThat(DeliveryStatus.PENDING.canTransitionTo(DeliveryStatus.OUT_FOR_DELIVERY)).isTrue();
        assertThat(DeliveryStatus.PENDING.canTransitionTo(DeliveryStatus.DELIVERED)).isFalse();
    }

    @Test
    void outForDeliveryMovesToDeliveredOrFailed() {
        assertThat(DeliveryStatus.OUT_FOR_DELIVERY.canTransitionTo(DeliveryStatus.DELIVERED)).isTrue();
        assertThat(DeliveryStatus.OUT_FOR_DELIVERY.canTransitionTo(DeliveryStatus.FAILED)).isTrue();
    }

    @Test
    void terminalStatesDoNotTransition() {
        assertThat(DeliveryStatus.DELIVERED.canTransitionTo(DeliveryStatus.OUT_FOR_DELIVERY)).isFalse();
        assertThat(DeliveryStatus.FAILED.canTransitionTo(DeliveryStatus.OUT_FOR_DELIVERY)).isFalse();
    }
}
