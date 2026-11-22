package com.yourteam.dnd.reference.race;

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
class RaceControllerTest {

    private static final RaceResponse RESPONSE = new RaceResponse(1L, "Human", "Versatile", 30);

    @Mock private RaceService service;

    @InjectMocks private RaceController controller;

    @Test
    void getAll_serviceReturnsRaces_returnsThem() {
        // Arrange
        when(service.findAll()).thenReturn(List.of(RESPONSE));

        // Act
        List<RaceResponse> result = controller.getAll();

        // Assert
        assertThat(result).containsExactly(RESPONSE);
    }

    @Test
    void getById_existingId_returnsRace() {
        // Arrange
        when(service.findById(1L)).thenReturn(RESPONSE);

        // Act
        RaceResponse result = controller.getById(1L);

        // Assert
        assertThat(result).isEqualTo(RESPONSE);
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
        RaceRequest request = new RaceRequest("Human", "Versatile", 30);
        when(service.create(request)).thenReturn(RESPONSE);

        // Act
        RaceResponse result = controller.create(request);

        // Assert
        verify(service).create(request);
        assertThat(result).isEqualTo(RESPONSE);
    }

    @Test
    void update_validRequest_delegatesToServiceWithId() {
        // Arrange
        RaceRequest request = new RaceRequest("Human", "Versatile", 30);
        when(service.update(1L, request)).thenReturn(RESPONSE);

        // Act
        RaceResponse result = controller.update(1L, request);

        // Assert
        verify(service).update(1L, request);
        assertThat(result).isEqualTo(RESPONSE);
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
