package com.yourteam.dnd.async;

import com.yourteam.dnd.character.CharacterResponse;
import com.yourteam.dnd.character.CharacterService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Запускає два незалежні повільні виклики одночасно (рендер листка і довідка із зовнішнього сервісу),
 * обробляє їхні збої через handle(...), об'єднує результати через thenCombine(...) і чекає не довше тайм-ауту.
 */
@Service
public class CharacterExportService {

    static final String FALLBACK_LORE = "Довідка тимчасово недоступна";

    private record Part<T>(T value, boolean failed) {
    }

    private final CharacterService characterService;
    private final SheetRenderer sheetRenderer;
    private final LoreClient loreClient;
    private final long timeoutMillis;

    public CharacterExportService(CharacterService characterService, SheetRenderer sheetRenderer,
                                  LoreClient loreClient,
                                  @Value("${app.async.export-timeout-ms:5000}") long timeoutMillis) {
        this.characterService = characterService;
        this.sheetRenderer = sheetRenderer;
        this.loreClient = loreClient;
        this.timeoutMillis = timeoutMillis;
    }

    @PreAuthorize("hasRole('ADMIN') or @characterSecurity.isOwner(#id, authentication)")
    public CharacterExport export(Long id) {
        CharacterResponse character = characterService.findById(id);

        // Обидва виклики стартують одразу, не чекаючи один на одного.
        CompletableFuture<Part<byte[]>> sheet = sheetRenderer.render(character)
                .handle((bytes, failure) -> failure == null
                        ? new Part<>(bytes, false)
                        : new Part<>(new byte[0], true));
        CompletableFuture<Part<String>> lore = loreClient.fetchLore(character.raceName(), character.className())
                .handle((text, failure) -> failure == null
                        ? new Part<>(text, false)
                        : new Part<>(FALLBACK_LORE, true));

        CompletableFuture<CharacterExport> combined = sheet.thenCombine(lore, (sheetPart, lorePart) ->
                new CharacterExport(character.id(), character.name(), sheetPart.value().length,
                        lorePart.value(), sheetPart.failed() || lorePart.failed()));

        try {
            return combined.get(timeoutMillis, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            combined.cancel(true);
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                    "Експорт триває надто довго, спробуйте пізніше");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Експорт перервано");
        } catch (ExecutionException e) {
            throw new IllegalStateException("Неочікуваний збій експорту", e.getCause());
        }
    }
}
