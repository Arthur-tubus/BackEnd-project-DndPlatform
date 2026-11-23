package com.yourteam.dnd.web;

import com.yourteam.dnd.reference.race.RaceController;
import com.yourteam.dnd.reference.race.RaceRequest;
import com.yourteam.dnd.reference.race.RaceResponse;
import com.yourteam.dnd.reference.race.RaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Spring-контекст не піднімається: реальний RequestMappingHandlerMapping у standalone MockMvc. */
@ExtendWith(MockitoExtension.class)
class PostCreatedTest {

    private static final String RACE_JSON = "{\"name\":\"Orc\",\"description\":\"Strong\",\"speed\":30}";

    @Mock private RaceService raceService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new RaceController(raceService), new ProbeController()).build();
    }

    // ---------- AC4: композитна анотація дає ті самі мета-анотації ----------

    @Test
    void createMethod_usesComposedAnnotation_hasPostMappingAndCreatedStatusAsMetaAnnotations() throws Exception {
        // Arrange
        Method create = RaceController.class.getMethod("create", RaceRequest.class);

        // Act
        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(create, RequestMapping.class);
        ResponseStatus responseStatus = AnnotatedElementUtils.findMergedAnnotation(create, ResponseStatus.class);

        // Assert
        assertThat(mapping).isNotNull();
        assertThat(mapping.method()).containsExactly(RequestMethod.POST);
        assertThat(responseStatus).isNotNull();
        assertThat(responseStatus.code()).isEqualTo(HttpStatus.CREATED);
    }

    // ---------- AC5: поведінка в роботі збігається з оригінальними анотаціями ----------

    @Test
    void createEndpoint_validPost_returnsCreatedStatusAndBody() throws Exception {
        // Arrange
        when(raceService.create(any())).thenReturn(new RaceResponse(4L, "Orc", "Strong", 30));

        // Act + Assert
        mockMvc.perform(post("/api/races").contentType(MediaType.APPLICATION_JSON).content(RACE_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.name").value("Orc"));
    }

    @Test
    void createEndpoint_putOnSameCollectionPath_isNotMappedAndReturnsMethodNotAllowed() throws Exception {
        // Arrange (нічого додатково)

        // Act + Assert
        mockMvc.perform(put("/api/races").contentType(MediaType.APPLICATION_JSON).content(RACE_JSON))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void otherEndpoints_withoutComposedAnnotation_keepTheirOwnStatus() throws Exception {
        // Arrange
        when(raceService.findAll()).thenReturn(java.util.List.of());

        // Act + Assert
        mockMvc.perform(get("/api/races")).andExpect(status().isOk());
    }

    @Test
    void aliasedValueAttribute_routesToCustomPath_andReturnsCreated() throws Exception {
        // Arrange (шлях задано через @PostCreated("/probe/items"))

        // Act + Assert
        mockMvc.perform(post("/probe/items"))
                .andExpect(status().isCreated());
    }

    /** Мінімальний контролер лише для перевірки @AliasFor на атрибуті value. */
    @RestController
    public static class ProbeController {

        @PostCreated("/probe/items")
        public String create() {
            return "ok";
        }
    }
}
