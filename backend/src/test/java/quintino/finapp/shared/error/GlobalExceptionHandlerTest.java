package quintino.finapp.shared.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import quintino.finapp.shared.security.LoggedInMockMvcConfiguration;

@WebMvcTest(GlobalExceptionHandlerTest.SampleController.class)
@Import({GlobalExceptionHandlerTest.SampleController.class, LoggedInMockMvcConfiguration.class})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn404WhenResourceIsNotFound() throws Exception {
        mockMvc.perform(get("/samples/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Registro não encontrado."));
    }

    @Test
    void shouldReturn409OnConflict() throws Exception {
        mockMvc.perform(get("/samples/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Nome já cadastrado."));
    }

    @Test
    void shouldReturn422WhenBusinessRuleIsBroken() throws Exception {
        mockMvc.perform(get("/samples/business-rule"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Regra violada."));
    }

    @Test
    void shouldHideInternalMessageOnUnexpectedError() throws Exception {
        mockMvc.perform(get("/samples/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Ocorreu um erro inesperado."));
    }

    @Test
    void shouldReturn400WithInvalidFieldsInPortugueseWhateverTheRequestLanguage() throws Exception {
        mockMvc.perform(post("/samples").contentType(MediaType.APPLICATION_JSON)
                        .header("Accept-Language", "en").content("{\"name\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Há campos inválidos."))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("não deve estar em branco"));
    }

    @Test
    void shouldReturn400NamingUnknownField() throws Exception {
        mockMvc.perform(post("/samples").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"a\", \"nme\": \"b\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("nme"))
                .andExpect(jsonPath("$.errors[0].message").value("campo desconhecido"));
    }

    @Test
    void shouldReturn400WhenBodyIsMalformed() throws Exception {
        mockMvc.perform(post("/samples").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Requisição inválida."));
    }

    @Test
    void shouldReturn405WhenMethodIsNotSupported() throws Exception {
        mockMvc.perform(delete("/samples"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.detail").value("Operação não permitida para este recurso."));
    }

    @RestController
    static class SampleController {

        @GetMapping("/samples/{error}")
        void fail(@PathVariable String error) {
            throw switch (error) {
                case "not-found" -> new ResourceNotFoundException("Registro não encontrado.");
                case "conflict" -> new ConflictException("Nome já cadastrado.");
                case "business-rule" -> new BusinessRuleException("Regra violada.");
                default -> new IllegalStateException("internal detail");
            };
        }

        @PostMapping("/samples")
        void create(@Valid @RequestBody SampleRequest request) {
        }

    }

    record SampleRequest(@NotBlank String name) {
    }

}
