package cl.tienda67.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * El total NO se recibe: lo calcula el servidor con los precios vigentes.
 * Los datos de tarjeta tampoco viajan ni se almacenan.
 */
public record PedidoRequest(
        @NotBlank(message = "Ingrese su nombre completo.")
        @Size(min = 3, max = 100, message = "Ingrese su nombre completo.")
        String nombre,

        @NotBlank(message = "Ingrese una dirección de envío válida.")
        @Size(min = 5, max = 200, message = "Ingrese una dirección de envío válida.")
        String direccion,

        @NotEmpty(message = "El pedido debe tener al menos un producto.")
        @Valid
        List<ItemPedidoRequest> items
) {}
