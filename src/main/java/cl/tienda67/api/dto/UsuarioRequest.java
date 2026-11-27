package cl.tienda67.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta/edición de usuarios desde el panel de administración. En edición la contraseña es opcional. */
public record UsuarioRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(min = 3, max = 100, message = "El nombre debe tener al menos 3 caracteres.")
        String nombre,

        @NotBlank(message = "El RUN es obligatorio.")
        @Pattern(regexp = "^[0-9Kk]{7,9}$", message = "RUN inválido (7 a 9 caracteres, sin puntos ni guion).")
        String run,

        @NotBlank(message = "El correo es obligatorio.")
        @Pattern(regexp = "(?i)^[^\\s@]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
                message = "Correo inválido (@duoc.cl, @profesor.duoc.cl o @gmail.com).")
        String correo,

        @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres.")
        String password,

        @NotBlank(message = "El rol es obligatorio.")
        String rol,

        String region,
        String comuna
) {}
