package cl.tienda67.api.service;

import cl.tienda67.api.dto.UsuarioRequest;
import cl.tienda67.api.dto.UsuarioResponse;
import cl.tienda67.api.exception.ApiException;
import cl.tienda67.api.model.Rol;
import cl.tienda67.api.model.Usuario;
import cl.tienda67.api.repository.PedidoRepository;
import cl.tienda67.api.repository.RefreshTokenRepository;
import cl.tienda67.api.repository.UsuarioRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestión de usuarios (solo ADMINISTRADOR, controlado en SecurityConfig). */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PedidoRepository pedidoRepository,
                          RefreshTokenRepository refreshTokenRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.desde(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest r) {
        if (r.password() == null || r.password().isBlank()) {
            throw ApiException.solicitudInvalida("La contraseña es obligatoria.");
        }
        String correo = r.correo().trim();
        String run = r.run().trim().toUpperCase();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw ApiException.conflicto("Este correo ya está registrado en el sistema.", "correo");
        }
        if (usuarioRepository.existsByRun(run)) {
            throw ApiException.conflicto("Este RUN ya está registrado en el sistema.", "run");
        }
        Usuario u = new Usuario();
        u.setCorreo(correo);
        u.setRun(run);
        u.setNombre(r.nombre().trim());
        u.setPassword(passwordEncoder.encode(r.password()));
        u.setRol(Rol.desde(r.rol()));
        u.setRegion(r.region() == null || r.region().isBlank() ? "Asignada por Admin" : r.region());
        u.setComuna(r.comuna() == null || r.comuna().isBlank() ? "Asignada por Admin" : r.comuna());
        return UsuarioResponse.desde(usuarioRepository.save(u));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest r) {
        Usuario u = buscar(id);
        String correo = r.correo().trim();
        String run = r.run().trim().toUpperCase();

        usuarioRepository.findByCorreoIgnoreCase(correo).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw ApiException.conflicto("Este correo ya está registrado en el sistema.", "correo");
        });
        if (!run.equals(u.getRun()) && usuarioRepository.existsByRun(run)) {
            throw ApiException.conflicto("Este RUN ya está registrado en el sistema.", "run");
        }
        u.setCorreo(correo);
        u.setRun(run);
        u.setNombre(r.nombre().trim());
        u.setRol(Rol.desde(r.rol()));
        if (r.region() != null && !r.region().isBlank()) u.setRegion(r.region());
        if (r.comuna() != null && !r.comuna().isBlank()) u.setComuna(r.comuna());
        if (r.password() != null && !r.password().isBlank()) {
            u.setPassword(passwordEncoder.encode(r.password()));
        }
        return UsuarioResponse.desde(usuarioRepository.save(u));
    }

    @Transactional
    public void eliminar(Long id, String correoSolicitante) {
        Usuario u = buscar(id);
        if (u.getCorreo().equalsIgnoreCase(correoSolicitante)) {
            throw ApiException.conflicto("No puedes eliminar tu propia cuenta mientras estás en sesión.", null);
        }
        if (pedidoRepository.existsByUsuario(u)) {
            throw ApiException.conflicto("No se puede eliminar un usuario que tiene pedidos asociados.", null);
        }
        refreshTokenRepository.deleteAll(refreshTokenRepository.findByUsuario(u));
        usuarioRepository.delete(u);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe un usuario con id " + id + "."));
    }
}
