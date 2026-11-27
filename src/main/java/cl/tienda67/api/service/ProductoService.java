package cl.tienda67.api.service;

import cl.tienda67.api.dto.ProductoRequest;
import cl.tienda67.api.dto.ProductoResponse;
import cl.tienda67.api.exception.ApiException;
import cl.tienda67.api.model.Producto;
import cl.tienda67.api.repository.ProductoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    private static final String IMAGEN_POR_DEFECTO = "/images/tienda67.jpg";
    private static final String DESCRIPCION_POR_DEFECTO = "Producto disponible en Tienda67.";

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar() {
        return repository.findAll().stream().map(ProductoResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoResponse.desde(buscar(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest r) {
        Producto p = new Producto();
        aplicar(p, r);
        return ProductoResponse.desde(repository.save(p));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest r) {
        Producto p = buscar(id);
        aplicar(p, r);
        return ProductoResponse.desde(repository.save(p));
    }

    @Transactional
    public void eliminar(Long id) {
        repository.delete(buscar(id));
    }

    private Producto buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe un producto con id " + id + "."));
    }

    private void aplicar(Producto p, ProductoRequest r) {
        p.setNombre(r.nombre().trim());
        p.setCategoria(r.categoria().trim());
        p.setPrecio(r.precio());
        p.setStock(r.stock());
        p.setImagen(r.imagen() == null || r.imagen().isBlank() ? IMAGEN_POR_DEFECTO : r.imagen().trim());
        p.setDescripcion(r.descripcion() == null || r.descripcion().isBlank()
                ? DESCRIPCION_POR_DEFECTO : r.descripcion().trim());
    }
}
