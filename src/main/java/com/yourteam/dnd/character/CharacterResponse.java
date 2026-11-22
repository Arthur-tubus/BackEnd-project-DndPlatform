package com.yourteam.dnd.character;

import java.time.LocalDateTime;

public record CharacterResponse(
        Long id, String name, int level,
        Long raceId, String raceName,
        Long classId, String className,
        int strength, int dexterity, int constitution,
        int intelligence, int wisdom, int charisma,
        int maxHp, String background,
        String ownerId, LocalDateTime createdAt
) {}