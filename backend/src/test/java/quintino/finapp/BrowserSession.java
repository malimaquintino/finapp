package quintino.finapp;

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

/** Real HTTP requests with its own cookies, as one browser does. Sends the CSRF token in every request. */
public class BrowserSession {

    private final CookieManager cookies = new CookieManager();
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();
    private final int port;

    public BrowserSession(int port) {
        this.port = port;
    }

    public HttpResponse<String> register(String name, String email, String password) throws Exception {
        get("/api/auth/me"); // delivers the CSRF cookie
        return post("/api/auth/register", "{\"name\": \"%s\", \"email\": \"%s\", \"password\": \"%s\"}"
                .formatted(name, email, password));
    }

    public HttpResponse<String> login(String email, String password) throws Exception {
        return send("POST", "/api/auth/login", "email=" + encode(email) + "&password=" + encode(password),
                "application/x-www-form-urlencoded", cookie("XSRF-TOKEN"));
    }

    public HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).build(), BodyHandlers.ofString());
    }

    public HttpResponse<String> post(String path, String json) throws Exception {
        return send("POST", path, json, "application/json", cookie("XSRF-TOKEN"));
    }

    public HttpResponse<String> put(String path, String json) throws Exception {
        return send("PUT", path, json, "application/json", cookie("XSRF-TOKEN"));
    }

    public HttpResponse<String> delete(String path) throws Exception {
        return send("DELETE", path, "", "application/json", cookie("XSRF-TOKEN"));
    }

    /** A null token is not sent. */
    public HttpResponse<String> send(String method, String path, String body, String contentType, String csrfToken)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", contentType)
                .method(method, BodyPublishers.ofString(body));
        if (csrfToken != null) {
            request.header("X-XSRF-TOKEN", csrfToken);
        }
        return client.send(request.build(), BodyHandlers.ofString());
    }

    /** Null when the cookie does not exist. */
    public String cookie(String name) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(name))
                .map(HttpCookie::getValue)
                .findFirst().orElse(null);
    }

    public URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

}
