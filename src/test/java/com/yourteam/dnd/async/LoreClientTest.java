package com.yourteam.dnd.async;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class LoreClientTest {

    @Mock private SimulatedLatency latency;

    @InjectMocks private LoreClient loreClient;

    @Test
    void fetchLore_raceAndClass_returnsCompletedFutureMentioningBoth() throws Exception {
        // Arrange (затримку замоковано, тест не чекає)

        // Act
        CompletableFuture<String> future = loreClient.fetchLore("Human", "Fighter");

        // Assert
        assertThat(future).isCompleted();
        assertThat(future.get()).contains("Human").contains("Fighter");
        verify(latency).pause();
    }
}
