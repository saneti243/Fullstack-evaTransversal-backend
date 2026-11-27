package cl.tienda67.api.dto;

import cl.tienda67.api.model.Pedido;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        LocalDateTime fecha,
        String nombreCliente,
        String correoUsuario,
        String direccion,
        int total,
        String estado,
        List<ItemPedidoResponse> items
) {
    public static PedidoResponse desde(Pedido p) {
        List<ItemPedidoResponse> items = p.getDetalles().stream()
                .map(d -> new ItemPedidoResponse(d.getProductoId(), d.getNombreProducto(),
                        d.getPrecioUnitario(), d.getCantidad(), d.getSubtotal()))
                .toList();
        return new PedidoResponse(p.getId(), p.getFecha(), p.getNombreCliente(),
                p.getUsuario().getCorreo(), p.getDireccion(), p.getTotal(), p.getEstado().name(), items);
    }
}
