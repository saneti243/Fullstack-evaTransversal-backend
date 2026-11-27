package cl.tienda67.api.controller;

import cl.tienda67.api.config.OpenApiConfig;
import cl.tienda67.api.dto.PedidoRequest;
import cl.tienda67.api.dto.PedidoResponse;
import cl.tienda67.api.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pedidos")
@Tag(name = "Pedidos", description = "Compras. Crear y ver los propios: cualquier usuario autenticado; ver todos: VENDEDOR o ADMINISTRADOR")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @Operation(summary = "Crear pedido (pagar carrito)",
            description = "El total y el descuento de stock los calcula el servidor. Responde 409 si no hay stock suficiente.")
    @PostMapping
    public ResponseEntity<PedidoResponse> crear(@Valid @RequestBody PedidoRequest request, Authentication authentication) {
        PedidoResponse creado = service.crear(authentication.getName(), request);
        return ResponseEntity.created(URI.create("/api/pedidos/" + creado.id())).body(creado);
    }

    @Operation(summary = "Listar todos los pedidos (VENDEDOR o ADMINISTRADOR)")
    @GetMapping
    public List<PedidoResponse> listarTodos() {
        return service.listarTodos();
    }

    @Operation(summary = "Listar mis pedidos")
    @GetMapping("/mis-pedidos")
    public List<PedidoResponse> misPedidos(Authentication authentication) {
        return service.listarDeUsuario(authentication.getName());
    }

    @Operation(summary = "Obtener un pedido", description = "Un cliente solo puede ver sus propios pedidos.")
    @GetMapping("/{id}")
    public PedidoResponse obtener(@PathVariable Long id, Authentication authentication) {
        boolean esPersonal = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR") || a.getAuthority().equals("ROLE_VENDEDOR"));
        return service.obtener(id, authentication.getName(), esPersonal);
    }
}
