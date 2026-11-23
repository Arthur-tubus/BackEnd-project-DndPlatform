package com.yourteam.dnd.character;

import com.yourteam.dnd.web.ApiExceptionHandler;
import com.yourteam.dnd.web.CurrentUserIdArgumentResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Реальні HTTP-запити через standalone MockMvc (без Spring-контексту, бази й мережі):
 * резолвер @CurrentUserId, composed-анотація @PostCreated і кастомна валідація.
 */
@ExtendWith(MockitoExtension.class)
class CharacterControllerWebTest {

    private static final String VALID_JSON = """
            {"name":"Thorin","level":3,"raceId":1,"classId":2,"strength":16,"dexterity":12,
             "constitution":15,"intelligence":10,"wisdom":11,"charisma":9,"maxHp":28,"background":"Test"}""";

    /** Сила 30 задає мінімум 9, а витривалість 8 нижча за нього. */
    private static final String UNBALANCED_JSON = """
            {"name":"Thorin","level":3,"raceId":1,"classId":2,"strength":30,"dexterity":12,
             "constitution":8,"intelligence":10,"wisdom":10,"charisma":10,"maxHp":28,"background":"Test"}""";

    private static final CharacterResponse RESPONSE = new CharacterResponse(
            1L, "Thorin", 3, 1L, "Human", 2L, "Fighter",
            16, 12, 15, 10, 11, 9, 28, "Test", "owner-1", null);

    @Mock private CharacterService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new CharacterController(service))
                .setCustomArgumentResolvers(new CurrentUserIdArgumentResolver())
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    // ---------- AC8: значення від резолвера реально використовується в тілі методу ----------

    @Test
    void getMine_authenticatedPrincipal_usesResolvedUserIdInsideMethod() throws Exception {
        // Arrange
        when(service.findAllByOwner("owner-1")).thenReturn(List.of(RESPONSE));

        // Act + Assert
        mockMvc.perform(get("/api/characters").principal(() -> "owner-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Thorin"));
        verify(service).findAllByOwner("owner-1");
    }

    @Test
    void getMine_differentPrincipal_asksServiceForThatUsersCharacters() throws Exception {
        // Arrange
        when(service.findAllByOwner("owner-2")).thenReturn(List.of());

        // Act + Assert
        mockMvc.perform(get("/api/characters").principal(() -> "owner-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        verify(service).findAllByOwner("owner-2");
    }

    @Test
    void create_validRequest_returnsCreatedAndPassesResolvedUserIdAsOwner() throws Exception {
        // Arrange
        when(service.create(any(CharacterRequest.class), eq("owner-1"))).thenReturn(RESPONSE);

        // Act
        mockMvc.perform(post("/api/characters")
                        .principal(() -> "owner-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value("owner-1"));

        // Assert
        ArgumentCaptor<CharacterRequest> captor = ArgumentCaptor.forClass(CharacterRequest.class);
        verify(service).create(captor.capture(), eq("owner-1"));
        assertThat(captor.getValue().name()).isEqualTo("Thorin");
        assertThat(captor.getValue().level()).isEqualTo(3);
    }

    @Test
    void getMine_requestWithoutPrincipal_returnsUnauthorizedAndSkipsService() throws Exception {
        // Arrange (принципала немає)

        // Act + Assert
        mockMvc.perform(get("/api/characters")).andExpect(status().isUnauthorized());
        verify(service, never()).findAllByOwner(any());
    }

    // ---------- AC2 і AC3 через реальний запит: кастомна валідація ----------

    @Test
    void create_unbalancedStats_returnsBadRequestNamingTheStatAndSkipsService() throws Exception {
        // Arrange (сила 30, витривалість 8 при мінімумі 9)

        // Act
        MvcResult result = mockMvc.perform(post("/api/characters")
                        .principal(() -> "owner-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UNBALANCED_JSON))
                .andExpect(status().isBadRequest())
                .andReturn();

        // Assert
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).contains("constitution").contains("9");
        verify(service, never()).create(any(), any());
    }
}
