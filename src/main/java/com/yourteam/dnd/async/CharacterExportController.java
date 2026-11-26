package com.yourteam.dnd.async;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/characters")
public class CharacterExportController {

    private final CharacterExportService exportService;

    public CharacterExportController(CharacterExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/{id}/export")
    public CharacterExport export(@PathVariable Long id) {
        return exportService.export(id);
    }
}
