package com.yourteam.dnd.character;

import com.yourteam.dnd.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CharacterControllerTest {

    @Mock private CharacterService service;
    @Mock private CurrentUser currentUser;

    @InjectMocks private CharacterController controller;

    @Test
    void getMine_userHasCharacters_asksServiceForCurrentUsersCharacters() {
        // Arrange
        CharacterResponse response = mock(CharacterResponse.class);
        when(currentUser.id()).thenReturn("owner-1");
        when(service.findAllByOwner("owner-1")).thenReturn(List.of(response));

        // Act
        List<CharacterResponse> result = controller.getMine();

        // Assert
        verify(service).findAllByOwner("owner-1");
        assertThat(result).containsExactly(response);
    }

    @Test
    void getMine_userHasNoCharacters_returnsEmptyList() {
        // Arrange
        when(currentUser.id()).thenReturn("owner-2");
        when(service.findAllByOwner("owner-2")).thenReturn(List.of());

        // Act
        List<CharacterResponse> result = controller.getMine();

        // Assert
        assertThat(result).isEmpty();
    }

    @Test
    void getById_existingId_returnsCharacter() {
        // Arrange
        CharacterResponse response = mock(CharacterResponse.class);
        when(service.findById(1L)).thenReturn(response);

        // Act
        CharacterResponse result = controller.getById(1L);

        // Assert
        assertThat(result).isSameAs(response);
    }

    @Test
    void getById_serviceThrowsNotFound_propagatesException() {
        // Arrange
        when(service.findById(99L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        // Act
        Throwable thrown = catchThrowable(() -> controller.getById(99L));

        // Assert
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void create_validRequest_passesCurrentUserIdAsOwner() {
        // Arrange
        CharacterRequest request = mock(CharacterRequest.class);
        CharacterResponse response = mock(CharacterResponse.class);
        when(currentUser.id()).thenReturn("owner-1");
        when(service.create(request, "owner-1")).thenReturn(response);

        // Act
        CharacterResponse result = controller.create(request);

        // Assert
        verify(service).create(request, "owner-1");
        assertThat(result).isSameAs(response);
    }

    @Test
    void update_validRequest_delegatesToServiceWithId() {
        // Arrange
        CharacterRequest request = mock(CharacterRequest.class);
        CharacterResponse response = mock(CharacterResponse.class);
        when(service.update(5L, request)).thenReturn(response);

        // Act
        CharacterResponse result = controller.update(5L, request);

        // Assert
        verify(service).update(5L, request);
        assertThat(result).isSameAs(response);
    }

    @Test
    void delete_existingId_delegatesToService() {
        // Arrange (нічого додатково не потрібно)

        // Act
        controller.delete(5L);

        // Assert
        verify(service).delete(5L);
    }

    @Test
    void delete_serviceThrowsNotFound_propagatesException() {
        // Arrange
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(service).delete(99L);

        // Act
        Throwable thrown = catchThrowable(() -> controller.delete(99L));

        // Assert
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
    }
}
