package cl.tienda67.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(min = 3, max = 100, message = "El nombre debe tener al menos 3 caracteres.")
        String nombre,

        @NotBlank(message = "El RUN es obligatorio.")
        @Pattern(regexp = "^[0-9Kk]{7,9}$", message = "RUN inválido. Use entre 7 y 9 caracteres, sin puntos ni guiones (Ej: 19011022K).")
        String run,

        @NotBlank(message = "El correo es obligatorio.")
        @Pattern(regexp = "(?i)^[^\\s@]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
                message = "Ingrese un correo válido (@duoc.cl, @profesor.duoc.cl o @gmail.com).")
        String correo,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres.")
        String password,

        @NotBlank(message = "Seleccione una región.")
        String region,

        @NotBlank(message = "Seleccione una comuna.")
        String comuna
) {}
