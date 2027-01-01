package quintino.finapp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import quintino.finapp.BrowserSession;
import quintino.finapp.TestcontainersConfiguration;

/** Real HTTP requests with real cookies, as a browser does. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class SessionFlowTest {

    private static final String PASSWORD = "correct horse";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private BrowserSession browser;

    @BeforeEach
    void registerAna() throws Exception {
        jdbc.update("truncate app_user cascade");
        browser = new BrowserSession(port);
        assertThat(register("Ana@Example.com ").statusCode()).isEqualTo(201);
    }

    @Test
    void shouldStoreOnlyTheHashOfThePassword() {
        assertThat(jdbc.queryForObject("select password_hash from app_user", String.class))
                .startsWith("{bcrypt}").doesNotContain(PASSWORD);
        assertThat(jdbc.queryForObject("select email from app_user", String.class)).isEqualTo("ana@example.com");
    }

    @Test
    void shouldNotLogInOnRegister() throws Exception {
        assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);
    }

    @Test
    void shouldReturn409WhenEmailIsAlreadyRegistered() throws Exception {
        assertThat(register("ANA@example.com").statusCode()).isEqualTo(409);
    }

    @Test
    void shouldLogInIgnoringCaseAndSpacesOfEmail() throws Exception {
        HttpResponse<String> login = browser.login(" ANA@example.com ", PASSWORD);

        assertThat(login.statusCode()).isEqualTo(204);
        assertThat(browser.get("/api/auth/me").body()).contains("\"name\":\"Ana\"", "\"email\":\"ana@example.com\"");
        assertThat(browser.get("/api/expenses").statusCode()).isEqualTo(200);
    }

    @Test
    void shouldProtectSessionCookieAndChangeItOnEachLogin() throws Exception {
        HttpResponse<String> login = browser.login("ana@example.com", PASSWORD);
        String firstSession = browser.cookie("JSESSIONID");

        assertThat(login.headers().allValues("Set-Cookie"))
                .anySatisfy(header -> assertThat(header)
                        .startsWith("JSESSIONID=").contains("HttpOnly").contains("SameSite=Lax"));
        browser.login("ana@example.com", PASSWORD);
        assertThat(browser.cookie("JSESSIONID")).isNotEqualTo(firstSession);
    }

    @Test
    void shouldGiveTheSameAnswerForUnknownEmailAndWrongPassword() throws Exception {
        HttpResponse<String> wrongPassword = browser.login("ana@example.com", "wrong password");
        HttpResponse<String> unknownEmail = browser.login("bruno@example.com", PASSWORD);
        HttpResponse<String> invalidEmail = browser.login("ana\0@example.com", PASSWORD);

        assertThat(wrongPassword.statusCode()).isEqualTo(401);
        assertThat(wrongPassword.body()).contains("\"detail\":\"E-mail ou senha inválidos\"");
        assertThat(wrongPassword.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(unknownEmail.statusCode()).isEqualTo(401);
        assertThat(unknownEmail.body()).isEqualTo(wrongPassword.body());
        assertThat(invalidEmail.body()).isEqualTo(wrongPassword.body());
    }

    @Test
    void shouldInvalidateSessionOnLogout() throws Exception {
        browser.login("ana@example.com", PASSWORD);
        String session = browser.cookie("JSESSIONID");

        assertThat(browser.post("/api/auth/logout", "").statusCode()).isEqualTo(204);

        // Sends the old cookie again, as someone who had copied it would do
        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(browser.uri("/api/auth/me")).header("Cookie", "JSESSIONID=" + session).build(),
                BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void shouldReturn401OnLogoutWithoutSession() throws Exception {
        HttpResponse<String> response = browser.post("/api/auth/logout", "");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("Entre com seu e-mail e senha para continuar.");
    }

    @Test
    void shouldAnswer401AsProblemDetailWithoutCreatingSession() throws Exception {
        HttpResponse<String> response = browser.get("/api/expenses");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(response.headers().firstValue("Location")).isEmpty();
        assertThat(browser.cookie("JSESSIONID")).isNull();
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissingOrInvalid() throws Exception {
        browser.login("ana@example.com", PASSWORD);

        for (String token : new String[] {null, "invalid"}) {
            HttpResponse<String> response =
                    browser.send("POST", "/api/expense-classifications", "{\"name\": \"Fixo\"}",
                            "application/json", token);
            assertThat(response.statusCode()).isEqualTo(403);
            assertThat(response.body()).contains("CSRF");
        }
        assertThat(browser.send("POST", "/api/auth/login", "", "application/x-www-form-urlencoded", null).statusCode())
                .isEqualTo(403);
    }

    @Test
    void shouldAcceptWritesWithTheCsrfTokenReceivedAfterLogin() throws Exception {
        browser.login("ana@example.com", PASSWORD);
        browser.get("/api/auth/me");

        HttpResponse<String> response =
                browser.post("/api/expense-classifications", "{\"name\": \"Fixo\"}");

        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void shouldNotLogPasswordOrHash(CapturedOutput output) throws Exception {
        browser.register("Carla", "carla@example.com", "secret");
        browser.login("ana@example.com", "secret-wrong-password");
        browser.login("ana@example.com", PASSWORD);

        assertThat(output).doesNotContain(PASSWORD).doesNotContain("secret").doesNotContain("{bcrypt}");
    }

    @Test
    void shouldShowLoginAndLogoutInSwagger() throws Exception {
        assertThat(browser.get("/v3/api-docs").body())
                .contains("\"/api/auth/login\"", "\"/api/auth/logout\"", "application/x-www-form-urlencoded");
    }

    private HttpResponse<String> register(String email) throws Exception {
        return browser.register("Ana", email, PASSWORD);
    }

}
