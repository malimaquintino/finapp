package quintino.finapp.expense.type.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseTypeController.class)
class ExpenseTypeControllerTest {

    private static final String PATH = "/api/expense-types";
    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseTypeService service;

    @MockitoBean
    private ExpenseClassificationService classificationService;

    @Test
    void shouldListWithClassificationNamesLoadedAtOnce() throws Exception {
        when(service.findAll()).thenReturn(List.of(type(1L, "Água", 7L), type(2L, "Cinema", 8L),
                type(3L, "Luz", 7L), type(4L, "Mercado", null)));
        when(classificationService.findAllByIds(Set.of(7L, 8L)))
                .thenReturn(List.of(classification(7L, "Fixo"), classification(8L, "Lazer")));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"id": 1, "name": "Água", "classificationId": 7, "classificationName": "Fixo"},
                          {"id": 2, "name": "Cinema", "classificationId": 8, "classificationName": "Lazer"},
                          {"id": 3, "name": "Luz", "classificationId": 7, "classificationName": "Fixo"},
                          {"id": 4, "name": "Mercado", "classificationId": null, "classificationName": null}
                        ]
                        """, JsonCompareMode.STRICT));
        verify(classificationService).findAllByIds(any());
        verifyNoMoreInteractions(classificationService);
    }

    @Test
    void shouldReturn201WithoutClassificationNameOnCreate() throws Exception {
        when(service.create("Água", 7L)).thenReturn(type(1L, "Água", 7L));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Água", "classificationId": 7}"""))
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        {"id": 1, "name": "Água", "classificationId": 7}""", JsonCompareMode.STRICT));
    }

    @Test
    void shouldRemoveClassificationWhenUpdateOmitsIt() throws Exception {
        when(service.update(1L, "Água", null)).thenReturn(type(1L, "Água", null));

        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body("Água")))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id": 1, "name": "Água", "classificationId": null}""", JsonCompareMode.STRICT));
        verify(service).update(1L, "Água", null);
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
        when(service.update(eq(99L), any(), any())).thenThrow(new ResourceNotFoundException("Não encontrado."));

        mockMvc.perform(put(PATH + "/99").contentType(MediaType.APPLICATION_JSON).content(body("Água")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn409WhenNameIsDuplicated() throws Exception {
        when(service.create(any(), any())).thenThrow(new ConflictException("Nome repetido."));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("Água")))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn422WhenClassificationDoesNotExist() throws Exception {
        when(service.create("Água", 99L)).thenThrow(new BusinessRuleException("Classificação inexistente."));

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
        ExpenseType type = new ExpenseType(name, classificationId, NOW);
        ReflectionTestUtils.setField(type, "id", id);
        return type;
    }

    private static ExpenseClassification classification(Long id, String name) {
        ExpenseClassification classification = new ExpenseClassification(name, NOW);
        ReflectionTestUtils.setField(classification, "id", id);
        return classification;
    }

    private static String body(String name) {
        return "{\"name\": \"" + name + "\"}";
    }

}
