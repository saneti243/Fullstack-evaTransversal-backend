package cl.tienda67.api.controller;

import cl.tienda67.api.config.OpenApiConfig;
import cl.tienda67.api.dto.ProductoRequest;
import cl.tienda67.api.dto.ProductoResponse;
import cl.tienda67.api.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "CRUD del catálogo. Lectura pública; crear/editar: VENDEDOR o ADMINISTRADOR; eliminar: ADMINISTRADOR")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @Operation(summary = "Listar productos (público)")
    @GetMapping
    public List<ProductoResponse> listar() {
        return service.listar();
    }

    @Operation(summary = "Obtener un producto por id (público)")
    @GetMapping("/{id}")
    public ProductoResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @Operation(summary = "Crear producto", security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT))
    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest request) {
        ProductoResponse creado = service.crear(request);
        return ResponseEntity.created(URI.create("/api/productos/" + creado.id())).body(creado);
    }

    @Operation(summary = "Actualizar producto", security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT))
    @PutMapping("/{id}")
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest request) {
        return service.actualizar(id, request);
    }

    @Operation(summary = "Eliminar producto (solo ADMINISTRADOR)", security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
