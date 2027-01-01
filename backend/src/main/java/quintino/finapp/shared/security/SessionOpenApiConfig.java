package quintino.finapp.shared.security;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.PasswordSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Shows login and logout in Swagger, which only finds controllers by itself. */
@Configuration(proxyBeanMethods = false)
class SessionOpenApiConfig {

    private static final String TAG = "auth-controller";

    @Bean
    OpenApiCustomizer sessionEndpoints() {
        return openApi -> openApi
                .path(SecurityConfig.LOGIN_PATH, new PathItem().post(new Operation()
                        .addTagsItem(TAG)
                        .operationId("login")
                        .requestBody(loginForm())
                        .responses(new ApiResponses()
                                .addApiResponse("204", new ApiResponse().description("Sessão iniciada"))
                                .addApiResponse("401", new ApiResponse().description("E-mail ou senha inválidos")))))
                .path(SecurityConfig.LOGOUT_PATH, new PathItem().post(new Operation()
                        .addTagsItem(TAG)
                        .operationId("logout")
                        .responses(new ApiResponses()
                                .addApiResponse("204", new ApiResponse().description("Sessão encerrada"))
                                .addApiResponse("401", new ApiResponse().description("Não há sessão")))));
    }

    private static RequestBody loginForm() {
        ObjectSchema form = new ObjectSchema();
        form.addProperty("email", new StringSchema());
        form.addProperty("password", new PasswordSchema());
        form.addRequiredItem("email");
        form.addRequiredItem("password");
        return new RequestBody().required(true).content(new Content()
                .addMediaType("application/x-www-form-urlencoded", new MediaType().schema(form)));
    }

}
