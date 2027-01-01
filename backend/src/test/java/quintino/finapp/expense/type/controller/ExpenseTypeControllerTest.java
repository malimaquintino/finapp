package quintino.finapp.expense.type.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ClassifiedExpenseType;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;
import quintino.finapp.shared.security.LoggedInMockMvcConfiguration;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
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

@WebMvcTest(ExpenseTypeController.class)
@Import(LoggedInMockMvcConfiguration.class)
class ExpenseTypeControllerTest {

    private static final String PATH = "/api/expense-types";
    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseTypeService service;

    @Test
    void shouldListWithClassificationNames() throws Exception {
        when(service.findAll(USER_ID)).thenReturn(List.of(
                new ClassifiedExpenseType(type(1L, "Água", 7L), "Fixo"),
                new ClassifiedExpenseType(type(2L, "Mercado", null), null)));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"id": 1, "name": "Água", "classificationId": 7, "classificationName": "Fixo"},
                          {"id": 2, "name": "Mercado", "classificationId": null, "classificationName": null}
                        ]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn201WithoutClassificationNameOnCreate() throws Exception {
        when(service.create(USER_ID, "Água", 7L)).thenReturn(type(1L, "Água", 7L));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Água", "classificationId": 7}"""))
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        {"id": 1, "name": "Água", "classificationId": 7}""", JsonCompareMode.STRICT));
    }

    @Test
    void shouldRemoveClassificationWhenUpdateOmitsIt() throws Exception {
        when(service.update(USER_ID, 1L, "Água", null)).thenReturn(type(1L, "Água", null));

        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body("Água")))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id": 1, "name": "Água", "classificationId": null}""", JsonCompareMode.STRICT));
        verify(service).update(USER_ID, 1L, "Água", null);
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
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body(" ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenNameExceeds80Characters() throws Exception {
        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body("a".repeat(81))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("deve ter no máximo 80 caracteres"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn404WhenUpdatingUnknownId() throws Exception {
        when(service.update(eq(USER_ID), eq(99L), any(), any()))
                .thenThrow(new ResourceNotFoundException("Não encontrado."));

        mockMvc.perform(put(PATH + "/99").contentType(MediaType.APPLICATION_JSON).content(body("Água")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn409WhenNameIsDuplicated() throws Exception {
        when(service.create(eq(USER_ID), any(), any())).thenThrow(new ConflictException("Nome repetido."));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("Água")))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn422WhenClassificationDoesNotExist() throws Exception {
        when(service.create(USER_ID, "Água", 99L)).thenThrow(new BusinessRuleException("Classificação inexistente."));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Água", "classificationId": 99}"""))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Classificação inexistente."));
    }

    @Test
    void shouldReturn405OnDelete() throws Exception {
        mockMvc.perform(delete(PATH + "/1")).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    private static ExpenseType type(Long id, String name, Long classificationId) {
        ExpenseType type = new ExpenseType(USER_ID, name, classificationId, NOW);
        ReflectionTestUtils.setField(type, "id", id);
        return type;
    }

    private static String body(String name) {
        return "{\"name\": \"" + name + "\"}";
    }

}
