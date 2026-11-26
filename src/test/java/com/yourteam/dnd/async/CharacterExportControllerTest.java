package com.yourteam.dnd.async;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Реальні HTTP-запити через standalone MockMvc, без Spring-контексту. */
@ExtendWith(MockitoExtension.class)
class CharacterExportControllerTest {

    @Mock private CharacterExportService exportService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CharacterExportController(exportService))
                .setControllerAdvice(new AsyncExceptionAdvice())
                .build();
    }

    @Test
    void export_existingCharacter_returnsCombinedExportAsJson() throws Exception {
        // Arrange
        when(exportService.export(1L))
                .thenReturn(new CharacterExport(1L, "Thorin", 120, "Lore", false));

        // Act + Assert
        mockMvc.perform(get("/api/characters/1/export"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.characterId").value(1))
                .andExpect(jsonPath("$.sheetSizeBytes").value(120))
                .andExpect(jsonPath("$.lore").value("Lore"))
                .andExpect(jsonPath("$.degraded").value(false));
    }

    @Test
    void export_executorRejectsTask_returnsServiceUnavailableWithRetryAfterInsteadOfServerError()
            throws Exception {
        // Arrange
        when(exportService.export(1L)).thenThrow(new TaskRejectedException("pool full"));

        // Act + Assert
        mockMvc.perform(get("/api/characters/1/export"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "5"))
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void export_waitTimesOut_returnsGatewayTimeout() throws Exception {
        // Arrange
        when(exportService.export(1L)).thenThrow(new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT));

        // Act + Assert
        mockMvc.perform(get("/api/characters/1/export"))
                .andExpect(status().isGatewayTimeout());
    }
}
