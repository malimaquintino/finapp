package quintino.finapp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;
import quintino.finapp.TestcontainersConfiguration;

/** Goes through every registered route, so it also covers the ones created in the future. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RouteProtectionTest {

    /** Section 3.3 of the specification. Login is not listed because it is a filter, not a route. */
    private static final Set<String> PUBLIC_ROUTES = Set.of(
            "POST /api/auth/register",
            "GET /actuator/health",
            "GET /swagger-ui.html",
            "GET /v3/api-docs",
            "GET /v3/api-docs.yaml",
            "GET /v3/api-docs/swagger-config");

    /** Refused by the server or by the Spring Security firewall before reaching any route. */
    private static final Set<RequestMethod> REFUSED_METHODS = Set.of(RequestMethod.TRACE, RequestMethod.QUERY);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Collection<RequestMappingInfoHandlerMapping> mappings;

    @Test
    void shouldRequireLoginInEveryRouteExceptThePublicOnes() throws Exception {
        Set<String> routes = routes();
        Set<String> withoutLogin = new TreeSet<>();
        for (String route : routes) {
            String[] parts = route.split(" ");
            String path = parts[1].replace("/**", "/1").replaceAll("\\{[^}]+}", "1");
            int status = mockMvc.perform(request(HttpMethod.valueOf(parts[0]), path).with(csrf()))
                    .andReturn().getResponse().getStatus();
            if (status != 401) {
                withoutLogin.add(route);
            }
        }

        assertThat(routes).contains("GET /api/expenses", "DELETE /api/incomes/{id}", "GET /api/auth/me");
        assertThat(withoutLogin).containsExactlyInAnyOrderElementsOf(PUBLIC_ROUTES);
    }

    private Set<String> routes() {
        Set<String> routes = new TreeSet<>();
        for (RequestMappingInfoHandlerMapping mapping : mappings) {
            for (RequestMappingInfo info : mapping.getHandlerMethods().keySet()) {
                Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
                // A route without methods, such as /error, answers all of them
                for (RequestMethod method : methods.isEmpty() ? RequestMethod.values()
                        : methods.toArray(RequestMethod[]::new)) {
                    if (methods.isEmpty() && REFUSED_METHODS.contains(method)) {
                        continue;
                    }
                    info.getPatternValues().forEach(pattern -> routes.add(method + " " + pattern));
                }
            }
        }
        return routes;
    }

}
