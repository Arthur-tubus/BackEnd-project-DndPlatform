package com.yourteam.dnd.character;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CharacterSecurityTest {

    @Mock private DndCharacterRepository repository;
    @Mock private Authentication authentication;

    @InjectMocks private CharacterSecurity characterSecurity;

    @Test
    void isOwner_callerIsOwner_returnsTrue() {
        // Arrange
        when(repository.findById(5L)).thenReturn(Optional.of(characterOwnedBy("owner-1")));
        when(authentication.getName()).thenReturn("owner-1");

        // Act
        boolean result = characterSecurity.isOwner(5L, authentication);

        // Assert
        assertThat(result).isTrue();
    }

    @Test
    void isOwner_callerIsNotOwner_returnsFalse() {
        // Arrange
        when(repository.findById(5L)).thenReturn(Optional.of(characterOwnedBy("owner-1")));
        when(authentication.getName()).thenReturn("someone-else");

        // Act
        boolean result = characterSecurity.isOwner(5L, authentication);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void isOwner_characterDoesNotExist_returnsTrueSoServiceCanAnswerNotFound() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // Act
        boolean result = characterSecurity.isOwner(99L, authentication);

        // Assert
        assertThat(result).isTrue();
        verifyNoInteractions(authentication);
    }

    private static DndCharacter characterOwnedBy(String ownerId) {
        DndCharacter character = new DndCharacter();
        character.setOwnerId(ownerId);
        return character;
    }
}
