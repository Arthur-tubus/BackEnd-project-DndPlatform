package com.yourteam.dnd.character;

import com.yourteam.dnd.web.CurrentUserId;
import com.yourteam.dnd.web.PostCreated;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/characters")
@RequiredArgsConstructor
public class CharacterController {

    private final CharacterService service;

    @GetMapping
    public List<CharacterResponse> getMine(@CurrentUserId String userId) {
        return service.findAllByOwner(userId);
    }

    @GetMapping("/{id}")
    public CharacterResponse getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostCreated
    public CharacterResponse create(@Valid @RequestBody CharacterRequest request,
                                    @CurrentUserId String userId) {
        return service.create(request, userId);
    }

    @PutMapping("/{id}")
    public CharacterResponse update(@PathVariable Long id, @Valid @RequestBody CharacterRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
