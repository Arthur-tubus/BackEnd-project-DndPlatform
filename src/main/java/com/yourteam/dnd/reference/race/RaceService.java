package com.yourteam.dnd.reference.race;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RaceService {

    private final RaceRepository repository;
    private final RaceMapper mapper;

    @Transactional(readOnly = true)
    public List<RaceResponse> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RaceResponse findById(Long id) {
        return mapper.toResponse(getOrThrow(id));
    }

    public RaceResponse create(RaceRequest request) {
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    public RaceResponse update(Long id, RaceRequest request) {
        Race race = getOrThrow(id);
        mapper.update(request, race);
        return mapper.toResponse(repository.save(race));
    }

    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private Race getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Race not found: " + id));
    }
}