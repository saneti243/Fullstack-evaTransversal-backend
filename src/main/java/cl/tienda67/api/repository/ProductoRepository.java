package cl.tienda67.api.repository;

import cl.tienda67.api.model.Producto;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /** Bloquea las filas mientras se descuenta stock, para evitar sobreventa con compras simultáneas. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id in :ids")
    List<Producto> buscarPorIdsParaActualizar(@Param("ids") Collection<Long> ids);
}
