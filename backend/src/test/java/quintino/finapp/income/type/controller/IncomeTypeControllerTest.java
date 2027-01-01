package quintino.finapp.income.type.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import quintino.finapp.income.type.entity.IncomeNature;
import quintino.finapp.income.type.entity.IncomeType;
import quintino.finapp.income.type.service.IncomeTypeService;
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

@WebMvcTest(IncomeTypeController.class)
@Import(LoggedInMockMvcConfiguration.class)
class IncomeTypeControllerTest {

    private static final String PATH = "/api/income-types";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IncomeTypeService service;

    @Test
    void shouldList() throws Exception {
        when(service.findAll(USER_ID))
                .thenReturn(List.of(type(2L, "Bônus", null), type(1L, "Salário", IncomeNature.FIXED)));

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"id": 2, "name": "Bônus", "nature": null},
                          {"id": 1, "name": "Salário", "nature": "FIXED"}
                        ]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldReturn201OnCreate() throws Exception {
        when(service.create(USER_ID, "Salário", IncomeNature.FIXED))
                .thenReturn(type(1L, "Salário", IncomeNature.FIXED));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Salário", "nature": "FIXED"}"""))
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        {"id": 1, "name": "Salário", "nature": "FIXED"}""", JsonCompareMode.STRICT));
    }

    @Test
    void shouldRemoveNatureWhenUpdateOmitsIt() throws Exception {
        when(service.update(USER_ID, 1L, "Salário", null)).thenReturn(type(1L, "Salário", null));

        mockMvc.perform(put(PATH + "/1").contentType(MediaType.APPLICATION_JSON).content(body("Salário")))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id": 1, "name": "Salário", "nature": null}""", JsonCompareMode.STRICT));
        verify(service).update(USER_ID, 1L, "Salário", null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"MONTHLY\"", "\"fixed\"", "\"\"", "0"})
    void shouldReturn400WhenNatureIsInvalid(String nature) throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Salário\", \"nature\": " + nature + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Requisição inválida."));
        verifyNoInteractions(service);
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

        mockMvc.perform(put(PATH + "/99").contentType(MediaType.APPLICATION_JSON).content(body("Salário")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn409WhenNameIsDuplicated() throws Exception {
        when(service.create(eq(USER_ID), any(), any())).thenThrow(new ConflictException("Nome repetido."));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body("Salário")))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn405OnDelete() throws Exception {
        mockMvc.perform(delete(PATH + "/1")).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    private static IncomeType type(Long id, String name, IncomeNature nature) {
        IncomeType type = new IncomeType(USER_ID, name, nature, Instant.parse("2026-01-10T12:00:00Z"));
        ReflectionTestUtils.setField(type, "id", id);
        return type;
    }

    private static String body(String name) {
        return "{\"name\": \"" + name + "\"}";
    }

}
