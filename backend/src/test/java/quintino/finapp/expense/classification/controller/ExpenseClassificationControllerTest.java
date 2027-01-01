package quintino.finapp.expense.classification.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static quintino.finapp.shared.security.LoggedInMockMvcConfiguration.USER_ID;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import quintino.finapp.expense.classification.controller.ExpenseClassificationController;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;
import quintino.finapp.shared.security.LoggedInMockMvcConfiguration;

@WebMvcTest(ExpenseClassificationController.class)
@Import(LoggedInMockMvcConfiguration.class)
class ExpenseClassificationControllerTest {

    private static final String PATH = "/api/expense-classifications";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseClassificationService service;

    @Test
    void shouldList() throws Exception {
        when(service.findAll(USER_ID)).thenReturn(List.of(classification(1L, "Fixo")));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().json("[{\"id\": 1, \"name\": \"Fixo\"}]", JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn201OnCreate() throws Exception {
        when(service.create(USER_ID, "Fixo"))
                .thenReturn(classification(1L, "Fixo"));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("Fixo")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Fixo"));
    }

    @Test
    void shouldReturn200OnUpdate() throws Exception {
        when(service.update(USER_ID, 1L, "Lazer"))
                .thenReturn(classification(1L, "Lazer"));

        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body("Lazer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lazer"));
    }

    @Test
    void shouldReturn400WhenNameHasNullCharacter() throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("a\\u0000b")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("contém um caractere inválido"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenNameIsBlank() throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("  ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenNameExceeds60Characters() throws Exception {
        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body("a".repeat(61))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("deve ter no máximo 60 caracteres"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn404WhenUpdatingUnknownId() throws Exception {
        when(service.update(eq(USER_ID), eq(99L), any())).thenThrow(new ResourceNotFoundException("Não encontrada."));

        mockMvc.perform(put(PATH + "/99").contentType(MediaType.APPLICATION_JSON).content(body("Fixo")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn409WhenNameIsDuplicated() throws Exception {
        when(service.create(eq(USER_ID), any())).thenThrow(new ConflictException("Nome repetido."));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("Fixo")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Nome repetido."));
    }

    @Test
    void shouldReturn405OnDelete() throws Exception {
        mockMvc.perform(delete(PATH + "/1")).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    private static ExpenseClassification classification(Long id, String name) {
        ExpenseClassification classification =
                new ExpenseClassification(USER_ID, name, Instant.parse("2026-01-10T12:00:00Z"));
        ReflectionTestUtils.setField(classification, "id", id);
        return classification;
    }

    private static String body(String name) {
        return "{\"name\": \"" + name + "\"}";
    }

}
