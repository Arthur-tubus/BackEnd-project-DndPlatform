package com.yourteam.dnd.reference.characterclass;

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
class CharacterClassControllerTest {

    @Mock private CharacterClassService service;

    @InjectMocks private CharacterClassController controller;

    @Test
    void getAll_serviceReturnsClasses_returnsThem() {
        // Arrange
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(service.findAll()).thenReturn(List.of(response));

        // Act
        List<CharacterClassResponse> result = controller.getAll();

        // Assert
        assertThat(result).containsExactly(response);
    }

    @Test
    void getById_existingId_returnsClass() {
        // Arrange
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(service.findById(1L)).thenReturn(response);

        // Act
        CharacterClassResponse result = controller.getById(1L);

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
    void create_validRequest_delegatesToServiceAndReturnsResult() {
        // Arrange
        CharacterClassRequest request = mock(CharacterClassRequest.class);
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(service.create(request)).thenReturn(response);

        // Act
        CharacterClassResponse result = controller.create(request);

        // Assert
        verify(service).create(request);
        assertThat(result).isSameAs(response);
    }

    @Test
    void update_validRequest_delegatesToServiceWithId() {
        // Arrange
        CharacterClassRequest request = mock(CharacterClassRequest.class);
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(service.update(1L, request)).thenReturn(response);

        // Act
        CharacterClassResponse result = controller.update(1L, request);

        // Assert
        verify(service).update(1L, request);
        assertThat(result).isSameAs(response);
    }

    @Test
    void delete_existingId_delegatesToService() {
        // Arrange (нічого додатково не потрібно)

        // Act
        controller.delete(3L);

        // Assert
        verify(service).delete(3L);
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
