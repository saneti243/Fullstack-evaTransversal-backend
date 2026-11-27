package cl.tienda67.api.dto;

import cl.tienda67.api.model.Usuario;

public record UsuarioResponse(
        Long id,
        String run,
        String nombre,
        String correo,
        String region,
        String comuna,
        String rol
) {
    public static UsuarioResponse desde(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getRun(), u.getNombre(), u.getCorreo(),
                u.getRegion(), u.getComuna(), u.getRol().valor());
    }
}
