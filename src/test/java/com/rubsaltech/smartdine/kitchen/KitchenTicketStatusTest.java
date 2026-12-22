package com.rubsaltech.smartdine.kitchen;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KitchenTicketStatusTest {

    @Test
    void pendingMovesToPreparingOrCancelled() {
        assertThat(KitchenTicketStatus.PENDING.canTransitionTo(KitchenTicketStatus.PREPARING)).isTrue();
        assertThat(KitchenTicketStatus.PENDING.canTransitionTo(KitchenTicketStatus.CANCELLED)).isTrue();
        assertThat(KitchenTicketStatus.PENDING.canTransitionTo(KitchenTicketStatus.READY)).isFalse();
    }

    @Test
    void readyOnlyMovesToServed() {
        assertThat(KitchenTicketStatus.READY.canTransitionTo(KitchenTicketStatus.SERVED)).isTrue();
        assertThat(KitchenTicketStatus.READY.canTransitionTo(KitchenTicketStatus.PREPARING)).isFalse();
    }
}
