package cl.tienda67.api.model;

/** Roles del sistema. El frontend los usa en minúscula (cliente, vendedor, administrador). */
public enum Rol {
    CLIENTE, VENDEDOR, ADMINISTRADOR;

    public String valor() {
        return name().toLowerCase();
    }

    public static Rol desde(String texto) {
        if (texto == null) {
            throw new IllegalArgumentException("El rol es obligatorio.");
        }
        try {
            return Rol.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Rol inválido. Valores permitidos: cliente, vendedor, administrador.");
        }
    }
}
