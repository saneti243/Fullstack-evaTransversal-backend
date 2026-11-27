package cl.tienda67.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductoRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(min = 3, max = 120, message = "El nombre debe tener al menos 3 caracteres.")
        String nombre,

        @NotBlank(message = "La categoría es obligatoria.")
        @Size(max = 60, message = "La categoría no puede superar los 60 caracteres.")
        String categoria,

        @NotNull(message = "El precio es obligatorio.")
        @Min(value = 1, message = "El precio debe ser un número mayor a 0.")
        Integer precio,

        @NotNull(message = "El stock es obligatorio.")
        @Min(value = 0, message = "El stock no puede ser negativo.")
        Integer stock,

        @Size(max = 255, message = "La ruta de la imagen es demasiado larga.")
        String imagen,

        @Size(max = 500, message = "La descripción no puede superar los 500 caracteres.")
        String descripcion
) {}
