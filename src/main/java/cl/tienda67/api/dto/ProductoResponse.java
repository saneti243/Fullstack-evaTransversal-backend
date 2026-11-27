package cl.tienda67.api.dto;

import cl.tienda67.api.model.Producto;

public record ProductoResponse(
        Long id,
        String nombre,
        String categoria,
        int precio,
        int stock,
        String imagen,
        String descripcion
) {
    public static ProductoResponse desde(Producto p) {
        return new ProductoResponse(p.getId(), p.getNombre(), p.getCategoria(), p.getPrecio(),
                p.getStock(), p.getImagen(), p.getDescripcion());
    }
}
