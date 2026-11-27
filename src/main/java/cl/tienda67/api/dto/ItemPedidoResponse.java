package cl.tienda67.api.dto;

public record ItemPedidoResponse(
        Long productoId,
        String nombreProducto,
        int precioUnitario,
        int cantidad,
        int subtotal
) {}
