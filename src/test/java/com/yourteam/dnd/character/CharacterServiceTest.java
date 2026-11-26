package com.yourteam.dnd.character;

import com.yourteam.dnd.async.CharacterNotifier;
import com.yourteam.dnd.reference.characterclass.CharacterClass;
import com.yourteam.dnd.reference.characterclass.CharacterClassRepository;
import com.yourteam.dnd.reference.race.Race;
import com.yourteam.dnd.reference.race.RaceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CharacterServiceTest {

    private static final CharacterResponse RESPONSE = new CharacterResponse(
            1L, "Thorin", 3, 1L, "Human", 2L, "Fighter",
            16, 12, 15, 10, 11, 9, 28, "Test", "owner-1", null);

    @Mock private DndCharacterRepository repository;
    @Mock private RaceRepository raceRepository;
    @Mock private CharacterClassRepository classRepository;
    @Mock private CharacterMapper mapper;
    @Mock private CharacterNotifier notifier;

    @InjectMocks private CharacterService service;

    // ---------- findAllByOwner ----------

    @Test
    void findAllByOwner_ownerHasCharacters_returnsMappedResponses() {
        // Arrange
        DndCharacter entity = character(1L, "owner-1");
        when(repository.findAllByOwnerId("owner-1")).thenReturn(List.of(entity));
        when(mapper.toResponse(entity)).thenReturn(RESPONSE);

        // Act
        List<CharacterResponse> result = service.findAllByOwner("owner-1");

        // Assert
        assertThat(result).containsExactly(RESPONSE);
    }

    @Test
    void findAllByOwner_ownerHasNoCharacters_returnsEmptyList() {
        // Arrange
        when(repository.findAllByOwnerId("nobody")).thenReturn(List.of());

        // Act
        List<CharacterResponse> result = service.findAllByOwner("nobody");

        // Assert
        assertThat(result).isEmpty();
        verify(mapper, never()).toResponse(any());
    }

    // ---------- findById ----------

    @Test
    void findById_existingId_returnsMappedResponse() {
        // Arrange
        DndCharacter entity = character(1L, "owner-1");
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(mapper.toResponse(entity)).thenReturn(RESPONSE);

        // Act
        CharacterResponse result = service.findById(1L);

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
    void create_validRequest_savesCharacterWithOwnerRaceAndClass() {
        // Arrange
        CharacterRequest request = request();
        DndCharacter mapped = new DndCharacter();
        mapped.setName("Thorin");
        Race race = race(1L);
        CharacterClass characterClass = characterClass(2L);
        when(mapper.toEntity(request)).thenReturn(mapped);
        when(raceRepository.findById(1L)).thenReturn(Optional.of(race));
        when(classRepository.findById(2L)).thenReturn(Optional.of(characterClass));
        when(repository.save(mapped)).thenReturn(mapped);
        when(mapper.toResponse(mapped)).thenReturn(RESPONSE);

        // Act
        CharacterResponse result = service.create(request, "owner-1");

        // Assert
        ArgumentCaptor<DndCharacter> captor = ArgumentCaptor.forClass(DndCharacter.class);
        verify(repository).save(captor.capture());
        DndCharacter saved = captor.getValue();
        assertThat(saved.getOwnerId()).isEqualTo("owner-1");
        assertThat(saved.getRace()).isSameAs(race);
        assertThat(saved.getCharacterClass()).isSameAs(characterClass);
        assertThat(result).isEqualTo(RESPONSE);
        verify(notifier).notifyCreated("owner-1", "Thorin");
    }

    @Test
    void create_notifierRejectsTask_stillSavesAndReturnsCharacter() {
        // Arrange
        CharacterRequest request = request();
        DndCharacter mapped = new DndCharacter();
        mapped.setName("Thorin");
        when(mapper.toEntity(request)).thenReturn(mapped);
        when(raceRepository.findById(1L)).thenReturn(Optional.of(race(1L)));
        when(classRepository.findById(2L)).thenReturn(Optional.of(characterClass(2L)));
        when(repository.save(mapped)).thenReturn(mapped);
        when(mapper.toResponse(mapped)).thenReturn(RESPONSE);
        doThrow(new TaskRejectedException("queue full")).when(notifier).notifyCreated(any(), any());

        // Act
        CharacterResponse result = service.create(request, "owner-1");

        // Assert: персонажа створено попри переповнену чергу сповіщень
        assertThat(result).isEqualTo(RESPONSE);
        verify(repository).save(mapped);
    }

    @Test
    void create_unknownRace_throwsBadRequestAndDoesNotSave() {
        // Arrange
        CharacterRequest request = request();
        when(mapper.toEntity(request)).thenReturn(new DndCharacter());
        when(raceRepository.findById(1L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.create(request, "owner-1"));

        // Assert
        assertStatus(thrown, HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
        verifyNoInteractions(notifier);
    }

    @Test
    void create_unknownClass_throwsBadRequestAndDoesNotSave() {
        // Arrange
        CharacterRequest request = request();
        when(mapper.toEntity(request)).thenReturn(new DndCharacter());
        when(raceRepository.findById(1L)).thenReturn(Optional.of(race(1L)));
        when(classRepository.findById(2L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.create(request, "owner-1"));

        // Assert
        assertStatus(thrown, HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
        verifyNoInteractions(notifier);
    }

    // ---------- update ----------

    @Test
    void update_existingCharacter_appliesRequestAndSaves() {
        // Arrange
        CharacterRequest request = request();
        DndCharacter existing = character(5L, "owner-1");
        Race race = race(1L);
        CharacterClass characterClass = characterClass(2L);
        when(repository.findById(5L)).thenReturn(Optional.of(existing));
        when(raceRepository.findById(1L)).thenReturn(Optional.of(race));
        when(classRepository.findById(2L)).thenReturn(Optional.of(characterClass));
        when(repository.save(existing)).thenReturn(existing);
        when(mapper.toResponse(existing)).thenReturn(RESPONSE);

        // Act
        CharacterResponse result = service.update(5L, request);

        // Assert
        verify(mapper).update(request, existing);
        verify(repository).save(existing);
        assertThat(existing.getRace()).isSameAs(race);
        assertThat(existing.getCharacterClass()).isSameAs(characterClass);
        assertThat(result).isEqualTo(RESPONSE);
    }

    @Test
    void update_missingCharacter_throwsNotFoundAndDoesNotSave() {
        // Arrange
        when(repository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.update(99L, request()));

        // Assert
        assertStatus(thrown, HttpStatus.NOT_FOUND);
        verify(mapper, never()).update(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void update_unknownRace_throwsBadRequestAndDoesNotSave() {
        // Arrange
        when(repository.findById(5L)).thenReturn(Optional.of(character(5L, "owner-1")));
        when(raceRepository.findById(1L)).thenReturn(Optional.empty());

        // Act
        Throwable thrown = catchThrowable(() -> service.update(5L, request()));

        // Assert
        assertStatus(thrown, HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
    }

    // ---------- delete ----------

    @Test
    void delete_existingCharacter_deletesIt() {
        // Arrange
        DndCharacter existing = character(5L, "owner-1");
        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        // Act
        service.delete(5L);

        // Assert
        verify(repository).delete(existing);
    }

    @Test
    void delete_missingCharacter_throwsNotFoundAndDeletesNothing() {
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

    private static CharacterRequest request() {
        return new CharacterRequest("Thorin", 3, 1L, 2L, 16, 12, 15, 10, 11, 9, 28, "Test");
    }

    private static DndCharacter character(Long id, String ownerId) {
        DndCharacter c = new DndCharacter();
        c.setId(id);
        c.setName("Thorin");
        c.setOwnerId(ownerId);
        return c;
    }

    private static Race race(Long id) {
        Race r = new Race();
        r.setId(id);
        r.setName("Human");
        return r;
    }

    private static CharacterClass characterClass(Long id) {
        CharacterClass c = new CharacterClass();
        c.setId(id);
        c.setName("Fighter");
        return c;
    }
}
