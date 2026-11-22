package com.yourteam.dnd.reference.race;

import jakarta.validation.constraints.*;

public record RaceRequest(
        @NotBlank @Size(max = 100) String name,
        String description,
        @Min(1) @Max(120) int speed
) {}