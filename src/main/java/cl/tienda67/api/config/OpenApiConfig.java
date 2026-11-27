package cl.tienda67.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI tienda67OpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API REST Tienda67")
                        .version("1.0.0")
                        .description("""
                                Backend de la tienda online Tienda67 (DSY1104 - Desarrollo Fullstack II).

                                Para probar endpoints protegidos: ejecute POST /api/auth/login, copie el `accessToken`,
                                presione el botón **Authorize** y pegue solo el token (sin la palabra Bearer).""")
                        .contact(new Contact().name("Equipo Tienda67")))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT,
                        new SecurityScheme()
                                .name(ESQUEMA_JWT)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
