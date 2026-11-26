package com.yourteam.dnd.async;

import com.yourteam.dnd.character.CharacterResponse;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

/** Приклад 2: повільна генерація документа листка персонажа (імітація рендеру PDF). */
@Component
public class SheetRenderer {

    private final SimulatedLatency latency;

    public SheetRenderer(SimulatedLatency latency) {
        this.latency = latency;
    }

    @Async(AsyncExecutorConfig.DOMAIN_EXECUTOR)
    public CompletableFuture<byte[]> render(CharacterResponse character) {
        latency.pause();
        String sheet = """
                ЛИСТОК ПЕРСОНАЖА
                Ім'я: %s
                Рівень: %d
                Раса: %s
                Клас: %s
                HP: %d
                STR %d  DEX %d  CON %d  INT %d  WIS %d  CHA %d
                """.formatted(character.name(), character.level(), character.raceName(), character.className(),
                character.maxHp(), character.strength(), character.dexterity(), character.constitution(),
                character.intelligence(), character.wisdom(), character.charisma());
        return CompletableFuture.completedFuture(sheet.getBytes(StandardCharsets.UTF_8));
    }
}
