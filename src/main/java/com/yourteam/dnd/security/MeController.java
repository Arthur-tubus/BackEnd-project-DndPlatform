package com.yourteam.dnd.security;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MeController {

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        return Map.of(
                "id", authentication.getName(),
                "type", authentication.getClass().getSimpleName(),
                "authorities", authentication.getAuthorities().stream().map(Object::toString).sorted().toList());
    }
}