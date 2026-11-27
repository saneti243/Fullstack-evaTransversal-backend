package cl.tienda67.api.controller;

import cl.tienda67.api.config.OpenApiConfig;
import cl.tienda67.api.dto.AuthResponse;
import cl.tienda67.api.dto.LoginRequest;
import cl.tienda67.api.dto.RefreshRequest;
import cl.tienda67.api.dto.RegistroRequest;
import cl.tienda67.api.dto.UsuarioResponse;
import cl.tienda67.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Registro, login, renovación de token y perfil")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Registrar cliente", description = "Crea una cuenta con rol CLIENTE (el rol no se puede elegir).")
    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }

    @Operation(summary = "Iniciar sesión", description = "Devuelve un access token JWT (corta duración) y un refresh token.")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "Renovar sesión", description = "Canjea un refresh token por un nuevo par de tokens (rotación).")
    @PostMapping("/refresh")
    public AuthResponse refrescar(@Valid @RequestBody RefreshRequest request) {
        return authService.refrescar(request.refreshToken());
    }

    @Operation(summary = "Cerrar sesión", description = "Revoca el refresh token indicado.")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.cerrarSesion(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Perfil del usuario autenticado", security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT))
    @GetMapping("/me")
    public UsuarioResponse perfil(Authentication authentication) {
        return authService.perfil(authentication.getName());
    }
}
