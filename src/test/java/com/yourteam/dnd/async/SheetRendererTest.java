package com.yourteam.dnd.async;

import com.yourteam.dnd.character.CharacterResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SheetRendererTest {

    private static final CharacterResponse CHARACTER = new CharacterResponse(
            1L, "Thorin", 3, 1L, "Human", 2L, "Fighter",
            16, 12, 15, 10, 11, 9, 28, "Test", "owner-1", null);

    @Mock private SimulatedLatency latency;

    @InjectMocks private SheetRenderer renderer;

    @Test
    void render_validCharacter_returnsCompletedFutureWithSheetContainingCharacterData() throws Exception {
        // Arrange (затримку замоковано, тест не чекає)

        // Act
        CompletableFuture<byte[]> future = renderer.render(CHARACTER);

        // Assert
        assertThat(future).isCompleted();
        String sheet = new String(future.get(), StandardCharsets.UTF_8);
        assertThat(sheet).contains("Thorin").contains("Human").contains("Fighter").contains("STR 16");
        verify(latency).pause();
    }
}
