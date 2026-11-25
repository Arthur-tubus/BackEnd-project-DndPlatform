package com.yourteam.dnd.character;

import com.yourteam.dnd.reference.characterclass.CharacterClass;
import com.yourteam.dnd.reference.characterclass.CharacterClassRepository;
import com.yourteam.dnd.aop.Audited;
import com.yourteam.dnd.aop.RateLimited;
import com.yourteam.dnd.aop.RetryOnFailure;
import com.yourteam.dnd.reference.race.Race;
import com.yourteam.dnd.reference.race.RaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CharacterService {

    private final DndCharacterRepository repository;
    private final RaceRepository raceRepository;
    private final CharacterClassRepository classRepository;
    private final CharacterMapper mapper;

    @Transactional(readOnly = true)
    public List<CharacterResponse> findAllByOwner(String ownerId) {
        return repository.findAllByOwnerId(ownerId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CharacterResponse findById(Long id) {
        return mapper.toResponse(getOrThrow(id));
    }

    @RateLimited(maxCalls = 10, perSeconds = 60)
    @Audited(action = "CHARACTER_CREATE")
    public CharacterResponse create(CharacterRequest request, String ownerId) {
        DndCharacter character = mapper.toEntity(request);
        character.setRace(findRace(request.raceId()));
        character.setCharacterClass(findClass(request.classId()));
        character.setOwnerId(ownerId);
        return mapper.toResponse(repository.save(character));
    }

    @RetryOnFailure(maxAttempts = 3)
    @Audited(action = "CHARACTER_UPDATE")
    @PreAuthorize("hasRole('ADMIN') or @characterSecurity.isOwner(#id, authentication)")
    public CharacterResponse update(Long id, CharacterRequest request) {
        DndCharacter character = getOrThrow(id);
        mapper.update(request, character);
        character.setRace(findRace(request.raceId()));
        character.setCharacterClass(findClass(request.classId()));
        return mapper.toResponse(repository.save(character));
    }

    @Audited(action = "CHARACTER_DELETE")
    @PreAuthorize("hasRole('ADMIN') or @characterSecurity.isOwner(#id, authentication)")
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private DndCharacter getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Character not found: " + id));
    }

    private Race findRace(Long id) {
        return raceRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Race not found: " + id));
    }

    private CharacterClass findClass(Long id) {
        return classRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Class not found: " + id));
    }
}