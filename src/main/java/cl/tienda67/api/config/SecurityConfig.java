package cl.tienda67.api.config;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

import cl.tienda67.api.security.JwtAuthenticationFilter;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Seguridad stateless con JWT. Toda la matriz de permisos por rol está en este archivo:
 *
 *  - Público:   registro, login, refresh, logout, lectura del catálogo, Swagger.
 *  - Autenticado (cualquier rol): perfil, crear pedido, "mis pedidos".
 *  - VENDEDOR o ADMINISTRADOR: crear/editar productos y ver todos los pedidos.
 *  - ADMINISTRADOR: eliminar productos y gestionar usuarios.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // API stateless con token en cabecera: no usa cookies de sesión
            .cors(Customizer.withDefaults())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h.frameOptions(f -> f.sameOrigin())) // necesario solo para la consola H2
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(antMatcher(HttpMethod.OPTIONS, "/**")).permitAll()
                .requestMatchers(antMatcher("/api/auth/register"), antMatcher("/api/auth/login"),
                        antMatcher("/api/auth/refresh"), antMatcher("/api/auth/logout")).permitAll()
                .requestMatchers(antMatcher("/v3/api-docs/**"), antMatcher("/swagger-ui.html"),
                        antMatcher("/swagger-ui/**"), antMatcher("/h2-console/**")).permitAll()

                .requestMatchers(antMatcher(HttpMethod.GET, "/api/productos/**")).permitAll()
                .requestMatchers(antMatcher(HttpMethod.POST, "/api/productos")).hasAnyRole("ADMINISTRADOR", "VENDEDOR")
                .requestMatchers(antMatcher(HttpMethod.PUT, "/api/productos/**")).hasAnyRole("ADMINISTRADOR", "VENDEDOR")
                .requestMatchers(antMatcher(HttpMethod.DELETE, "/api/productos/**")).hasRole("ADMINISTRADOR")

                .requestMatchers(antMatcher("/api/usuarios/**")).hasRole("ADMINISTRADOR")

                .requestMatchers(antMatcher(HttpMethod.GET, "/api/pedidos")).hasAnyRole("ADMINISTRADOR", "VENDEDOR")

                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) ->
                        escribirError(response, 401, "Unauthorized",
                                "Debes iniciar sesión o tu sesión expiró.", request.getRequestURI()))
                .accessDeniedHandler((request, response, e) ->
                        escribirError(response, 403, "Forbidden",
                                "No tienes permisos para realizar esta acción.", request.getRequestURI())))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void escribirError(jakarta.servlet.http.HttpServletResponse response, int status,
                                      String error, String mensaje, String ruta) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                java.time.Instant.now(), status, error, mensaje, ruta.replace("\"", "")));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") String origenesPermitidos) {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origenes = Arrays.stream(origenesPermitidos.split(",")).map(String::trim).toList();
        config.setAllowedOrigins(origenes);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", config);
        return fuente;
    }
}
