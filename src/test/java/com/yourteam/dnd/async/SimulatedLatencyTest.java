package com.yourteam.dnd.async;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class SimulatedLatencyTest {

    @Test
    void pause_zeroLatency_returnsImmediately() {
        // Arrange
        SimulatedLatency latency = new SimulatedLatency(0);

        // Act
        Throwable thrown = catchThrowable(latency::pause);

        // Assert
        assertThat(thrown).isNull();
    }

    @Test
    void pause_negativeLatency_isTreatedAsNoDelay() {
        // Arrange
        SimulatedLatency latency = new SimulatedLatency(-5);

        // Act
        Throwable thrown = catchThrowable(latency::pause);

        // Assert
        assertThat(thrown).isNull();
    }

    @Test
    void pause_threadIsInterrupted_throwsIllegalStateAndKeepsInterruptFlag() {
        // Arrange
        SimulatedLatency latency = new SimulatedLatency(10_000);
        Thread.currentThread().interrupt();

        // Act
        Throwable thrown = catchThrowable(latency::pause);
        boolean flagKept = Thread.interrupted(); // читаємо й одразу скидаємо прапорець

        // Assert
        assertThat(thrown).isInstanceOf(IllegalStateException.class);
        assertThat(flagKept).isTrue();
    }
}
