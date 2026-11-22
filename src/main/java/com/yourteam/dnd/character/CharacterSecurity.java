package com.yourteam.dnd.character;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("characterSecurity")
@RequiredArgsConstructor
public class CharacterSecurity {

    private final DndCharacterRepository repository;

    public boolean isOwner(Long characterId, Authentication authentication) {
        return repository.findById(characterId)
                .map(c -> c.getOwnerId().equals(authentication.getName()))
                .orElse(true); // якщо запису немає, нехай сервіс поверне 404, а не 403
    }
}