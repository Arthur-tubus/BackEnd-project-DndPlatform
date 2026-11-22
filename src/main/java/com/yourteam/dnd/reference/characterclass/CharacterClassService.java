package com.yourteam.dnd.reference.characterclass;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CharacterClassService {

    private final CharacterClassRepository repository;
    private final CharacterClassMapper mapper;

    @Transactional(readOnly = true)
    public List<CharacterClassResponse> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CharacterClassResponse findById(Long id) {
        return mapper.toResponse(getOrThrow(id));
    }

    public CharacterClassResponse create(CharacterClassRequest request) {
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    public CharacterClassResponse update(Long id, CharacterClassRequest request) {
        CharacterClass сharacterсlass = getOrThrow(id);
        mapper.update(request, сharacterсlass);
        return mapper.toResponse(repository.save(сharacterсlass));
    }

    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private CharacterClass getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Class not found: " + id));
    }
}