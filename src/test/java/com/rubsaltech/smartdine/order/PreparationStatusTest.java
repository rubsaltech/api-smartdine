package com.rubsaltech.smartdine.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PreparationStatusTest {

    @Test
    void followsTheLinearSrsLifecycle() {
        assertThat(PreparationStatus.NOT_FIRED.canTransitionTo(PreparationStatus.PENDING)).isTrue();
        assertThat(PreparationStatus.PENDING.canTransitionTo(PreparationStatus.PREPARING)).isTrue();
        assertThat(PreparationStatus.PREPARING.canTransitionTo(PreparationStatus.READY)).isTrue();
        assertThat(PreparationStatus.READY.canTransitionTo(PreparationStatus.SERVED)).isTrue();
        assertThat(PreparationStatus.SERVED.canTransitionTo(PreparationStatus.NOT_FIRED)).isFalse();
    }

    @Test
    void rejectsSkippingStages() {
        assertThat(PreparationStatus.NOT_FIRED.canTransitionTo(PreparationStatus.PREPARING)).isFalse();
        assertThat(PreparationStatus.PENDING.canTransitionTo(PreparationStatus.READY)).isFalse();
        assertThat(PreparationStatus.PREPARING.canTransitionTo(PreparationStatus.SERVED)).isFalse();
    }
}
