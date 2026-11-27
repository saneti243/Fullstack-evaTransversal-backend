package cl.tienda67.api.repository;

import cl.tienda67.api.model.RefreshToken;
import cl.tienda67.api.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    List<RefreshToken> findByUsuario(Usuario usuario);
}
