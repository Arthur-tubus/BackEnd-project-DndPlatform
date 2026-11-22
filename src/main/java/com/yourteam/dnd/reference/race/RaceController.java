package com.yourteam.dnd.reference.race;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/races")
@RequiredArgsConstructor
public class RaceController {

    private final RaceService service;

    @GetMapping
    public List<RaceResponse> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public RaceResponse getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RaceResponse create(@Valid @RequestBody RaceRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public RaceResponse update(@PathVariable Long id, @Valid @RequestBody RaceRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}