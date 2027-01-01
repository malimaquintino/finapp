package quintino.finapp.shared.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** For controller tests: the real security rules, with every request sent by a logged-in user and with CSRF token. */
@TestConfiguration(proxyBeanMethods = false)
@Import({SecurityConfig.class, CurrentUserProvider.class})
public class LoggedInMockMvcConfiguration {

    public static final Long USER_ID = 7L;

    @Bean
    MockMvcBuilderCustomizer loggedInRequests() {
        return builder -> builder.defaultRequest(get("/")
                .with(user(new AuthenticatedUser(USER_ID, "ana@example.com", "hash")))
                .with(csrf()));
    }

}
