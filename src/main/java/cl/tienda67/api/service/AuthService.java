package cl.tienda67.api.service;

import cl.tienda67.api.dto.AuthResponse;
import cl.tienda67.api.dto.LoginRequest;
import cl.tienda67.api.dto.RegistroRequest;
import cl.tienda67.api.dto.UsuarioResponse;
import cl.tienda67.api.exception.ApiException;
import cl.tienda67.api.model.RefreshToken;
import cl.tienda67.api.model.Rol;
import cl.tienda67.api.model.Usuario;
import cl.tienda67.api.repository.RefreshTokenRepository;
import cl.tienda67.api.repository.UsuarioRepository;
import cl.tienda67.api.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro, login, renovación (refresh) y cierre de sesión. */
@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long diasRefresh;

    public AuthService(UsuarioRepository usuarioRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${app.jwt.refresh-expiration-days}") long diasRefresh) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.diasRefresh = diasRefresh;
    }

    /** El registro público SIEMPRE crea clientes. Los roles de personal los asigna un administrador. */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest r) {
        String correo = r.correo().trim();
        String run = r.run().trim().toUpperCase();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw ApiException.conflicto("Este correo ya está registrado.", "correo");
        }
        if (usuarioRepository.existsByRun(run)) {
            throw ApiException.conflicto("Este RUN ya está registrado.", "run");
        }
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(r.nombre().trim());
        u.setCorreo(correo);
        u.setPassword(passwordEncoder.encode(r.password()));
        u.setRegion(r.region());
        u.setComuna(r.comuna());
        u.setRol(Rol.CLIENTE);
        return UsuarioResponse.desde(usuarioRepository.save(u));
    }

    @Transactional
    public AuthResponse login(LoginRequest r) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(r.correo().trim())
                .filter(u -> passwordEncoder.matches(r.password(), u.getPassword()))
                // Mismo mensaje para "correo inexistente" y "contraseña incorrecta": no revela qué falló.
                .orElseThrow(() -> ApiException.noAutenticado("Correo o contraseña incorrectos."));
        return emitirTokens(usuario);
    }

    /**
     * Renueva la sesión con rotación: el refresh token usado queda revocado y se entrega uno nuevo.
     * Si llega un token YA revocado se asume robo/reuso y se revocan todos los tokens del usuario.
     */
    @Transactional
    public AuthResponse refrescar(String refreshToken) {
        RefreshToken guardado = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(() -> ApiException.noAutenticado("Refresh token inválido."));

        if (guardado.isRevocado()) {
            refreshTokenRepository.findByUsuario(guardado.getUsuario()).forEach(t -> t.setRevocado(true));
            throw ApiException.noAutenticado("Refresh token reutilizado. Inicia sesión nuevamente.");
        }
        if (guardado.getExpiraEn().isBefore(Instant.now())) {
            throw ApiException.noAutenticado("La sesión expiró. Inicia sesión nuevamente.");
        }
        guardado.setRevocado(true);
        return emitirTokens(guardado.getUsuario());
    }

    @Transactional
    public void cerrarSesion(String refreshToken) {
        refreshTokenRepository.findByTokenHash(hash(refreshToken)).ifPresent(t -> t.setRevocado(true));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .map(UsuarioResponse::desde)
                .orElseThrow(() -> ApiException.noAutenticado("Usuario no encontrado."));
    }

    private AuthResponse emitirTokens(Usuario usuario) {
        byte[] aleatorio = new byte[32];
        RANDOM.nextBytes(aleatorio);
        String refreshPlano = Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);

        RefreshToken rt = new RefreshToken();
        rt.setTokenHash(hash(refreshPlano));
        rt.setUsuario(usuario);
        rt.setExpiraEn(Instant.now().plus(Duration.ofDays(diasRefresh)));
        refreshTokenRepository.save(rt);

        return new AuthResponse(jwtService.generarAccessToken(usuario), refreshPlano, "Bearer",
                jwtService.getSegundosExpiracion(), UsuarioResponse.desde(usuario));
    }

    private static String hash(String valor) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
