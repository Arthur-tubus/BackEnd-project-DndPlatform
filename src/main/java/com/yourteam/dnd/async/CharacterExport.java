package com.yourteam.dnd.async;

/** Підсумок експорту. degraded = true означає, що одна з частин не вдалася й замінена запасним значенням. */
public record CharacterExport(Long characterId, String characterName, int sheetSizeBytes,
                              String lore, boolean degraded) {
}
