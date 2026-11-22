package com.yourteam.dnd.reference.race;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RaceServiceTest {

    private static final RaceResponse RESPONSE = new RaceResponse(1L, "Human", "Versatile", 30);

    @Mock private RaceRepository repository;
    @Mock private RaceMapper mapper;

    @InjectMocks private RaceService service;

    // ---------- findAll ----------

    @Test
    void findAll_racesExist_returnsMappedResponses() {
        // Arrange
        Race human = race(1L, "Human");
        when(repository.findAll()).thenReturn(List.of(human));
        when(mapper.toResponse(human)).thenReturn(RESPONSE);

        // Act
        List<RaceResponse> result = service.findAll();

        // Assert
        assertThat(result).containsExactly(RESPONSE);
    }

    @Test
    void findAll_noRaces_returnsEmptyList() {
        // Arrange
        when(repository.findAll()).thenReturn(List.of());

        // Act
        List<RaceResponse> result = service.findAll();

        // Assert
        assertThat(result).isEmpty();
        verify(mapper, never()).toResponse(any());
    }

    // ---------- findById ----------

    @Test
    void findById_existingId_returnsMappedResponse() {
        // Arrange
        Race human = race(1L, "Human");
        when(repository.findById(1L)).thenReturn(Optional.of(human));
        when(mapper.toResponse(human)).thenReturn(RESPONSE);

        // Act
        RaceResponse result = service.findById(1L);

        // Assert
        assertThat(result).isEqualTo(RESPONSE);
    }

    @Test
    void findById_missingId_throwsNotFound() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.findById(99L));

        // Assert
        assertStatus(thrown, HttpStatus.NOT_FOUND);
        verify(mapper, never()).toResponse(any());
    }

    // ---------- create ----------

    @Test
    void create_validRequest_savesMappedEntityAndReturnsResponse() {
        // Arrange
        RaceRequest request = new RaceRequest("Orc", "Strong", 30);
        Race mapped = race(null, "Orc");
        Race saved = race(4L, "Orc");
        RaceResponse response = new RaceResponse(4L, "Orc", "Strong", 30);
        when(mapper.toEntity(request)).thenReturn(mapped);
        when(repository.save(mapped)).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(response);

        // Act
        RaceResponse result = service.create(request);

        // Assert
        ArgumentCaptor<Race> captor = ArgumentCaptor.forClass(Race.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(mapped);
        assertThat(result).isEqualTo(response);
    }

    @Test
    void create_repositoryRejectsDuplicateName_propagatesExceptionAndReturnsNothing() {
        // Arrange
        RaceRequest request = new RaceRequest("Human", "Duplicate", 30);
        Race mapped = race(null, "Human");
        when(mapper.toEntity(request)).thenReturn(mapped);
        when(repository.save(mapped)).thenThrow(new DataIntegrityViolationException("duplicate name"));

        // Act
        Throwable thrown = catchThrowable(() -> service.create(request));

        // Assert
        assertThat(thrown).isInstanceOf(DataIntegrityViolationException.class);
        verify(mapper, never()).toResponse(any());
    }

    // ---------- update ----------

    @Test
    void update_existingRace_appliesRequestAndSaves() {
        // Arrange
        RaceRequest request = new RaceRequest("Elf", "Graceful", 35);
        Race existing = race(2L, "Elf");
        when(repository.findById(2L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);
        when(mapper.toResponse(existing)).thenReturn(RESPONSE);

        // Act
        RaceResponse result = service.update(2L, request);

        // Assert
        verify(mapper).update(request, existing);
        verify(repository).save(existing);
        assertThat(result).isEqualTo(RESPONSE);
    }

    @Test
    void update_missingRace_throwsNotFoundAndDoesNotSave() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.update(99L, new RaceRequest("Elf", "x", 30)));

        // Assert
        assertStatus(thrown, HttpStatus.NOT_FOUND);
        verify(mapper, never()).update(any(), any());
        verify(repository, never()).save(any());
    }

    // ---------- delete ----------

    @Test
    void delete_existingRace_deletesIt() {
        // Arrange
        Race existing = race(3L, "Dwarf");
        when(repository.findById(3L)).thenReturn(Optional.of(existing));

        // Act
        service.delete(3L);

        // Assert
        verify(repository).delete(existing);
    }

    @Test
    void delete_missingRace_throwsNotFoundAndDeletesNothing() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.delete(99L));

        // Assert
        assertStatus(thrown, HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private static void assertStatus(Throwable thrown, HttpStatus expected) {
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) thrown).getStatusCode()).isEqualTo(expected);
    }

    private static Race race(Long id, String name) {
        Race race = new Race();
        race.setId(id);
        race.setName(name);
        return race;
    }
}
