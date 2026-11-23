package com.yourteam.dnd.character;

import com.yourteam.dnd.character.validation.ValidStatBalance;
import jakarta.validation.constraints.*;

@ValidStatBalance
public record CharacterRequest(
        @NotBlank @Size(max = 150) String name,
        @Min(1) @Max(20) int level,
        @NotNull Long raceId,
        @NotNull Long classId,
        @Min(1) @Max(30) int strength,
        @Min(1) @Max(30) int dexterity,
        @Min(1) @Max(30) int constitution,
        @Min(1) @Max(30) int intelligence,
        @Min(1) @Max(30) int wisdom,
        @Min(1) @Max(30) int charisma,
        @Min(1) int maxHp,
        String background
) {}
