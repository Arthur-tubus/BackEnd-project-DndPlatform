package com.yourteam.dnd.reference.characterclass;

import jakarta.validation.constraints.*;

public record CharacterClassRequest(
        @NotBlank @Size(max = 100) String name,
        String description,
        @Min(4) @Max(100) int hitDie
) {}