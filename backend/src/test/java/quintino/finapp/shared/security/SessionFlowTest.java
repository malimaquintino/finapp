package quintino.finapp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;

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
import quintino.finapp.TestcontainersConfiguration;

/** Real HTTP requests with real cookies, as a browser does. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class SessionFlowTest {

    private static final String PASSWORD = "correct horse";

    private final CookieManager cookies = new CookieManager();
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void registerAna() throws Exception {
        jdbc.update("delete from app_user");
        assertThat(get("/api/auth/me").statusCode()).isEqualTo(401); // delivers the CSRF cookie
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
        assertThat(get("/api/auth/me").statusCode()).isEqualTo(401);
    }

    @Test
    void shouldReturn409WhenEmailIsAlreadyRegistered() throws Exception {
        assertThat(register("ANA@example.com").statusCode()).isEqualTo(409);
    }

    @Test
    void shouldLogInIgnoringCaseAndSpacesOfEmail() throws Exception {
        HttpResponse<String> login = login(" ANA@example.com ", PASSWORD);

        assertThat(login.statusCode()).isEqualTo(204);
        assertThat(get("/api/auth/me").body()).contains("\"name\":\"Ana\"", "\"email\":\"ana@example.com\"");
        assertThat(get("/api/expenses").statusCode()).isEqualTo(200);
    }

    @Test
    void shouldProtectSessionCookieAndChangeItOnEachLogin() throws Exception {
        HttpResponse<String> login = login("ana@example.com", PASSWORD);
        String firstSession = cookie("JSESSIONID");

        assertThat(login.headers().allValues("Set-Cookie"))
                .anySatisfy(header -> assertThat(header)
                        .startsWith("JSESSIONID=").contains("HttpOnly").contains("SameSite=Lax"));
        login("ana@example.com", PASSWORD);
        assertThat(cookie("JSESSIONID")).isNotEqualTo(firstSession);
    }

    @Test
    void shouldGiveTheSameAnswerForUnknownEmailAndWrongPassword() throws Exception {
        HttpResponse<String> wrongPassword = login("ana@example.com", "wrong password");
        HttpResponse<String> unknownEmail = login("bruno@example.com", PASSWORD);
        HttpResponse<String> invalidEmail = login("ana\0@example.com", PASSWORD);

        assertThat(wrongPassword.statusCode()).isEqualTo(401);
        assertThat(wrongPassword.body()).contains("\"detail\":\"E-mail ou senha inválidos\"");
        assertThat(wrongPassword.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(unknownEmail.statusCode()).isEqualTo(401);
        assertThat(unknownEmail.body()).isEqualTo(wrongPassword.body());
        assertThat(invalidEmail.body()).isEqualTo(wrongPassword.body());
    }

    @Test
    void shouldInvalidateSessionOnLogout() throws Exception {
        login("ana@example.com", PASSWORD);
        String session = cookie("JSESSIONID");

        assertThat(post("/api/auth/logout", "", "application/json").statusCode()).isEqualTo(204);

        // Sends the old cookie again, as someone who had copied it would do
        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(uri("/api/auth/me")).header("Cookie", "JSESSIONID=" + session).build(),
                BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void shouldReturn401OnLogoutWithoutSession() throws Exception {
        HttpResponse<String> response = post("/api/auth/logout", "", "application/json");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("Entre com seu e-mail e senha para continuar.");
    }

    @Test
    void shouldAnswer401AsProblemDetailWithoutCreatingSession() throws Exception {
        HttpResponse<String> response = get("/api/expenses");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(response.headers().firstValue("Location")).isEmpty();
        assertThat(cookie("JSESSIONID")).isNull();
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissingOrInvalid() throws Exception {
        login("ana@example.com", PASSWORD);

        for (String token : new String[] {null, "invalid"}) {
            HttpResponse<String> response =
                    post("/api/expense-classifications", "{\"name\": \"Fixo\"}", "application/json", token);
            assertThat(response.statusCode()).isEqualTo(403);
            assertThat(response.body()).contains("CSRF");
        }
        assertThat(post("/api/auth/login", "", "application/x-www-form-urlencoded", null).statusCode())
                .isEqualTo(403);
    }

    @Test
    void shouldAcceptWritesWithTheCsrfTokenReceivedAfterLogin() throws Exception {
        login("ana@example.com", PASSWORD);
        get("/api/auth/me");

        HttpResponse<String> response =
                post("/api/expense-classifications", "{\"name\": \"Fixo\"}", "application/json");

        assertThat(response.statusCode()).isEqualTo(201);
        jdbc.update("delete from expense_classification");
    }

    @Test
    void shouldNotLogPasswordOrHash(CapturedOutput output) throws Exception {
        register("carla@example.com", "secret");
        login("ana@example.com", "secret-wrong-password");
        login("ana@example.com", PASSWORD);

        assertThat(output).doesNotContain(PASSWORD).doesNotContain("secret").doesNotContain("{bcrypt}");
    }

    @Test
    void shouldShowLoginAndLogoutInSwagger() throws Exception {
        assertThat(get("/v3/api-docs").body())
                .contains("\"/api/auth/login\"", "\"/api/auth/logout\"", "application/x-www-form-urlencoded");
    }

    private HttpResponse<String> register(String email) throws Exception {
        return register(email, PASSWORD);
    }

    private HttpResponse<String> register(String email, String password) throws Exception {
        return post("/api/auth/register", "{\"name\": \"Ana\", \"email\": \"%s\", \"password\": \"%s\"}"
                .formatted(email, password), "application/json");
    }

    private HttpResponse<String> login(String email, String password) throws Exception {
        return post("/api/auth/login", "email=" + encode(email) + "&password=" + encode(password),
                "application/x-www-form-urlencoded");
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).build(), BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body, String contentType) throws Exception {
        return post(path, body, contentType, cookie("XSRF-TOKEN"));
    }

    private HttpResponse<String> post(String path, String body, String contentType, String csrfToken)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", contentType)
                .POST(BodyPublishers.ofString(body));
        if (csrfToken != null) {
            request.header("X-XSRF-TOKEN", csrfToken);
        }
        return client.send(request.build(), BodyHandlers.ofString());
    }

    private String cookie(String name) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(name))
                .map(HttpCookie::getValue)
                .findFirst().orElse(null);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

}
