package com.yourteam.dnd.reference.characterclass;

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

/**
 * DTO-записи тут замокані, щоб тест не залежав від порядку полів у CharacterClassRequest/Response.
 * Сервіс просто передає їх у мапер, а сам мапер теж замоканий.
 */
@ExtendWith(MockitoExtension.class)
class CharacterClassServiceTest {

    @Mock private CharacterClassRepository repository;
    @Mock private CharacterClassMapper mapper;

    @InjectMocks private CharacterClassService service;

    // ---------- findAll ----------

    @Test
    void findAll_classesExist_returnsMappedResponses() {
        // Arrange
        CharacterClass fighter = characterClass(1L, "Fighter");
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(repository.findAll()).thenReturn(List.of(fighter));
        when(mapper.toResponse(fighter)).thenReturn(response);

        // Act
        List<CharacterClassResponse> result = service.findAll();

        // Assert
        assertThat(result).containsExactly(response);
    }

    @Test
    void findAll_noClasses_returnsEmptyList() {
        // Arrange
        when(repository.findAll()).thenReturn(List.of());

        // Act
        List<CharacterClassResponse> result = service.findAll();

        // Assert
        assertThat(result).isEmpty();
        verify(mapper, never()).toResponse(any());
    }

    // ---------- findById ----------

    @Test
    void findById_existingId_returnsMappedResponse() {
        // Arrange
        CharacterClass fighter = characterClass(1L, "Fighter");
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(repository.findById(1L)).thenReturn(Optional.of(fighter));
        when(mapper.toResponse(fighter)).thenReturn(response);

        // Act
        CharacterClassResponse result = service.findById(1L);

        // Assert
        assertThat(result).isSameAs(response);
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
        CharacterClassRequest request = mock(CharacterClassRequest.class);
        CharacterClass mapped = characterClass(null, "Cleric");
        CharacterClass saved = characterClass(4L, "Cleric");
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(mapper.toEntity(request)).thenReturn(mapped);
        when(repository.save(mapped)).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(response);

        // Act
        CharacterClassResponse result = service.create(request);

        // Assert
        ArgumentCaptor<CharacterClass> captor = ArgumentCaptor.forClass(CharacterClass.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(mapped);
        assertThat(result).isSameAs(response);
    }

    @Test
    void create_repositoryRejectsDuplicateName_propagatesExceptionAndReturnsNothing() {
        // Arrange
        CharacterClassRequest request = mock(CharacterClassRequest.class);
        CharacterClass mapped = characterClass(null, "Fighter");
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
    void update_existingClass_appliesRequestAndSaves() {
        // Arrange
        CharacterClassRequest request = mock(CharacterClassRequest.class);
        CharacterClass existing = characterClass(2L, "Wizard");
        CharacterClassResponse response = mock(CharacterClassResponse.class);
        when(repository.findById(2L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);
        when(mapper.toResponse(existing)).thenReturn(response);

        // Act
        CharacterClassResponse result = service.update(2L, request);

        // Assert
        verify(mapper).update(request, existing);
        verify(repository).save(existing);
        assertThat(result).isSameAs(response);
    }

    @Test
    void update_missingClass_throwsNotFoundAndDoesNotSave() {
        // Arrange
        CharacterClassRequest request = mock(CharacterClassRequest.class);
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.update(99L, request));

        // Assert
        assertStatus(thrown, HttpStatus.NOT_FOUND);
        verify(mapper, never()).update(any(), any());
        verify(repository, never()).save(any());
    }

    // ---------- delete ----------

    @Test
    void delete_existingClass_deletesIt() {
        // Arrange
        CharacterClass existing = characterClass(3L, "Rogue");
        when(repository.findById(3L)).thenReturn(Optional.of(existing));

        // Act
        service.delete(3L);

        // Assert
        verify(repository).delete(existing);
    }

    @Test
    void delete_missingClass_throwsNotFoundAndDeletesNothing() {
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

    private static CharacterClass characterClass(Long id, String name) {
        CharacterClass characterClass = new CharacterClass();
        characterClass.setId(id);
        characterClass.setName(name);
        return characterClass;
    }
}
