package quintino.finapp.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.security.LoggedInMockMvcConfiguration;
import quintino.finapp.user.entity.User;
import quintino.finapp.user.service.UserService;

@WebMvcTest(AuthController.class)
@Import(LoggedInMockMvcConfiguration.class)
class AuthControllerTest {

    private static final User ANA = new User("Ana", "ana@example.com", "{bcrypt}hash", Instant.EPOCH);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService service;

    @Test
    void shouldRegisterAnsweringOnlyNameAndEmail() throws Exception {
        when(service.register("Ana", "ana@example.com", "12345678")).thenReturn(ANA);

        register("Ana", "ana@example.com", "12345678")
                .andExpect(status().isCreated())
                .andExpect(content().json("{\"name\": \"Ana\", \"email\": \"ana@example.com\"}",
                        JsonCompareMode.STRICT));
    }

    @Test
    void shouldAcceptSpacesAroundEmail() throws Exception {
        when(service.register(any(), any(), any())).thenReturn(ANA);

        register("Ana", "  ana@example.com ", "12345678").andExpect(status().isCreated());
    }

    @Test
    void shouldReturn409WhenEmailIsDuplicated() throws Exception {
        when(service.register(any(), any(), any()))
                .thenThrow(new ConflictException("Já existe um usuário com este e-mail."));

        register("Ana", "ana@example.com", "12345678")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um usuário com este e-mail."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ana", "ana@", "@example.com", "ana lima@example.com", "ana\\u0000@example.com"})
    void shouldReturn400WhenEmailIsInvalid(String email) throws Exception {
        register("Ana", email, "12345678")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("email"));
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturn400WhenNameIsBlankOrTooLong() throws Exception {
        for (String name : new String[] {" ", "a".repeat(101)}) {
            register(name, "ana@example.com", "12345678")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.length()").value(1))
                    .andExpect(jsonPath("$.errors[0].field").value("name"));
        }
    }

    @Test
    void shouldReturn400WhenPasswordHasLessThan8Characters() throws Exception {
        register("Ana", "ana@example.com", "1234567")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("password"))
                .andExpect(jsonPath("$.errors[0].message").value("deve ter no mínimo 8 caracteres"));
    }

    @Test
    void shouldLimitPasswordTo72BytesAndNot72Characters() throws Exception {
        when(service.register(any(), any(), any())).thenReturn(ANA);

        register("Ana", "ana@example.com", "a".repeat(72)).andExpect(status().isCreated());
        register("Ana", "ana@example.com", "é".repeat(36)).andExpect(status().isCreated());
        for (String password : new String[] {"a".repeat(73), "é".repeat(37)}) {
            register("Ana", "ana@example.com", password)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("password"));
        }
    }

    @Test
    void shouldReturn400WhenFieldsAreMissing() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3));
    }

    @Test
    void shouldReturnUserOfTheSession() throws Exception {
        when(service.findById(LoggedInMockMvcConfiguration.USER_ID)).thenReturn(ANA);

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"name\": \"Ana\", \"email\": \"ana@example.com\"}",
                        JsonCompareMode.STRICT));
        verify(service).findById(LoggedInMockMvcConfiguration.USER_ID);
    }

    @Test
    void shouldNotShowPasswordInToString() {
        assertThat(new RegisterRequest("Ana", "ana@example.com", "my-secret").toString())
                .doesNotContain("my-secret");
    }

    private ResultActions register(String name, String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"%s\", \"email\": \"%s\", \"password\": \"%s\"}"
                        .formatted(name, email, password)));
    }

}
