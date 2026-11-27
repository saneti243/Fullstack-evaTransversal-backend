package cl.tienda67.api.repository;

import cl.tienda67.api.model.Pedido;
import cl.tienda67.api.model.Usuario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByUsuarioOrderByFechaDesc(Usuario usuario);
    List<Pedido> findAllByOrderByFechaDesc();
    boolean existsByUsuario(Usuario usuario);
}
