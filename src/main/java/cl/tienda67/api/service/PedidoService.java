package cl.tienda67.api.service;

import cl.tienda67.api.dto.ItemPedidoRequest;
import cl.tienda67.api.dto.PedidoRequest;
import cl.tienda67.api.dto.PedidoResponse;
import cl.tienda67.api.exception.ApiException;
import cl.tienda67.api.model.DetallePedido;
import cl.tienda67.api.model.EstadoPedido;
import cl.tienda67.api.model.Pedido;
import cl.tienda67.api.model.Producto;
import cl.tienda67.api.model.Usuario;
import cl.tienda67.api.repository.PedidoRepository;
import cl.tienda67.api.repository.ProductoRepository;
import cl.tienda67.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio principal: convertir un carrito en un pedido pagado.
 * El servidor es la única fuente de verdad de precios, stock y totales.
 */
@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public PedidoService(PedidoRepository pedidoRepository, ProductoRepository productoRepository,
                         UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public PedidoResponse crear(String correoUsuario, PedidoRequest r) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correoUsuario)
                .orElseThrow(() -> ApiException.noAutenticado("Usuario no encontrado."));

        // 1) Unifica líneas repetidas del mismo producto (suma cantidades).
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (ItemPedidoRequest item : r.items()) {
            cantidades.merge(item.productoId(), item.cantidad(), Integer::sum);
        }

        // 2) Carga y bloquea los productos para descontar stock sin sobreventa.
        Map<Long, Producto> productos = productoRepository.buscarPorIdsParaActualizar(cantidades.keySet())
                .stream().collect(Collectors.toMap(Producto::getId, Function.identity()));

        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setNombreCliente(r.nombre().trim());
        pedido.setDireccion(r.direccion().trim());
        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado(EstadoPedido.PAGADO);

        int total = 0;
        for (Map.Entry<Long, Integer> linea : cantidades.entrySet()) {
            Producto producto = productos.get(linea.getKey());
            if (producto == null) {
                throw ApiException.noEncontrado("El producto con id " + linea.getKey() + " ya no está disponible.");
            }
            int cantidad = linea.getValue();
            if (producto.getStock() < cantidad) {
                throw ApiException.conflicto("Stock insuficiente para \"" + producto.getNombre()
                        + "\". Disponible: " + producto.getStock() + ".", null);
            }
            producto.setStock(producto.getStock() - cantidad);

            DetallePedido detalle = new DetallePedido();
            detalle.setProductoId(producto.getId());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setPrecioUnitario(producto.getPrecio());
            detalle.setCantidad(cantidad);
            pedido.agregarDetalle(detalle);
            total += detalle.getSubtotal();
        }
        pedido.setTotal(total);

        return PedidoResponse.desde(pedidoRepository.save(pedido));
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarTodos() {
        return pedidoRepository.findAllByOrderByFechaDesc().stream().map(PedidoResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarDeUsuario(String correo) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> ApiException.noAutenticado("Usuario no encontrado."));
        return pedidoRepository.findByUsuarioOrderByFechaDesc(usuario).stream().map(PedidoResponse::desde).toList();
    }

    /** Un cliente solo puede ver sus propios pedidos; el personal (vendedor/admin) puede ver cualquiera. */
    @Transactional(readOnly = true)
    public PedidoResponse obtener(Long id, String correoSolicitante, boolean esPersonal) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe un pedido con id " + id + "."));
        if (!esPersonal && !pedido.getUsuario().getCorreo().equalsIgnoreCase(correoSolicitante)) {
            throw ApiException.prohibido("No tienes permisos para ver este pedido.");
        }
        return PedidoResponse.desde(pedido);
    }
}
