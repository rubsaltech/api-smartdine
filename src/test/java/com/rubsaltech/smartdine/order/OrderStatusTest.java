package com.rubsaltech.smartdine.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void openCanOnlyMoveToConfirmedOrCancelled() {
        assertThat(OrderStatus.OPEN.canTransitionTo(OrderStatus.CONFIRMED)).isTrue();
        assertThat(OrderStatus.OPEN.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.OPEN.canTransitionTo(OrderStatus.REJECTED)).isFalse();
        assertThat(OrderStatus.OPEN.canTransitionTo(OrderStatus.COMPLETED)).isFalse();
    }

    @Test
    void pendingAcceptanceCanOnlyMoveToConfirmedOrRejected() {
        assertThat(OrderStatus.PENDING_ACCEPTANCE.canTransitionTo(OrderStatus.CONFIRMED)).isTrue();
        assertThat(OrderStatus.PENDING_ACCEPTANCE.canTransitionTo(OrderStatus.REJECTED)).isTrue();
        assertThat(OrderStatus.PENDING_ACCEPTANCE.canTransitionTo(OrderStatus.CANCELLED)).isFalse();
    }

    @Test
    void confirmedCanOnlyMoveToCompletedOrCancelled() {
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.COMPLETED)).isTrue();
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.OPEN)).isFalse();
    }

    @Test
    void terminalStatusesAllowNoFurtherTransitions() {
        for (OrderStatus terminal : new OrderStatus[] {OrderStatus.REJECTED, OrderStatus.COMPLETED, OrderStatus.CANCELLED}) {
            assertThat(terminal.isTerminal()).isTrue();
            for (OrderStatus target : OrderStatus.values()) {
                assertThat(terminal.canTransitionTo(target)).isFalse();
            }
        }
    }
}
