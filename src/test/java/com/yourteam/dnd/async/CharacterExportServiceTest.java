package com.yourteam.dnd.async;

import com.yourteam.dnd.character.CharacterResponse;
import com.yourteam.dnd.character.CharacterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Логіка об'єднання, обробки збоїв і тайм-ауту; асинхронні залежності замоковано, Spring не потрібен. */
@ExtendWith(MockitoExtension.class)
class CharacterExportServiceTest {

    private static final CharacterResponse CHARACTER = new CharacterResponse(
            1L, "Thorin", 3, 1L, "Human", 2L, "Fighter",
            16, 12, 15, 10, 11, 9, 28, "Test", "owner-1", null);

    @Mock private CharacterService characterService;
    @Mock private SheetRenderer sheetRenderer;
    @Mock private LoreClient loreClient;

    private CharacterExportService service;

    @BeforeEach
    void setUp() {
        service = new CharacterExportService(characterService, sheetRenderer, loreClient, 200);
    }

    @Test
    void export_bothCallsSucceed_returnsCombinedExport() {
        // Arrange
        when(characterService.findById(1L)).thenReturn(CHARACTER);
        when(sheetRenderer.render(CHARACTER)).thenReturn(CompletableFuture.completedFuture(new byte[12]));
        when(loreClient.fetchLore("Human", "Fighter")).thenReturn(CompletableFuture.completedFuture("Lore"));

        // Act
        CharacterExport result = service.export(1L);

        // Assert
        assertThat(result.characterId()).isEqualTo(1L);
        assertThat(result.characterName()).isEqualTo("Thorin");
        assertThat(result.sheetSizeBytes()).isEqualTo(12);
        assertThat(result.lore()).isEqualTo("Lore");
        assertThat(result.degraded()).isFalse();
    }

    @Test
    void export_loreCallFails_returnsExportWithFallbackLoreInsteadOfError() {
        // Arrange
        when(characterService.findById(1L)).thenReturn(CHARACTER);
        when(sheetRenderer.render(CHARACTER)).thenReturn(CompletableFuture.completedFuture(new byte[12]));
        when(loreClient.fetchLore("Human", "Fighter"))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("external service down")));

        // Act
        CharacterExport result = service.export(1L);

        // Assert
        assertThat(result.lore()).isEqualTo(CharacterExportService.FALLBACK_LORE);
        assertThat(result.sheetSizeBytes()).isEqualTo(12);
        assertThat(result.degraded()).isTrue();
    }

    @Test
    void export_sheetRenderingFails_returnsExportWithEmptySheetInsteadOfError() {
        // Arrange
        when(characterService.findById(1L)).thenReturn(CHARACTER);
        when(sheetRenderer.render(CHARACTER))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("render failed")));
        when(loreClient.fetchLore("Human", "Fighter")).thenReturn(CompletableFuture.completedFuture("Lore"));

        // Act
        CharacterExport result = service.export(1L);

        // Assert
        assertThat(result.sheetSizeBytes()).isZero();
        assertThat(result.lore()).isEqualTo("Lore");
        assertThat(result.degraded()).isTrue();
    }

    @Test
    void export_futuresNeverComplete_stopsWaitingAfterTimeoutAndStartedBothCalls() {
        // Arrange
        CharacterExportService fastTimeout =
                new CharacterExportService(characterService, sheetRenderer, loreClient, 50);
        when(characterService.findById(1L)).thenReturn(CHARACTER);
        when(sheetRenderer.render(CHARACTER)).thenReturn(new CompletableFuture<>());
        when(loreClient.fetchLore("Human", "Fighter")).thenReturn(new CompletableFuture<>());

        // Act
        Throwable thrown = catchThrowable(() -> fastTimeout.export(1L));

        // Assert: очікування обмежене, а обидва виклики були запущені, не чекаючи один на одного
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) thrown).getStatusCode()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
        verify(sheetRenderer).render(CHARACTER);
        verify(loreClient).fetchLore("Human", "Fighter");
    }

    @Test
    void export_executorRejectsTask_propagatesTaskRejectedExceptionAndSkipsSecondCall() {
        // Arrange
        when(characterService.findById(1L)).thenReturn(CHARACTER);
        when(sheetRenderer.render(CHARACTER)).thenThrow(new TaskRejectedException("pool full"));

        // Act
        Throwable thrown = catchThrowable(() -> service.export(1L));

        // Assert
        assertThat(thrown).isInstanceOf(TaskRejectedException.class);
        verifyNoInteractions(loreClient);
    }

    @Test
    void export_missingCharacter_propagatesNotFoundAndStartsNothing() {
        // Arrange
        when(characterService.findById(99L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        // Act
        Throwable thrown = catchThrowable(() -> service.export(99L));

        // Assert
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(sheetRenderer, loreClient);
    }
}
