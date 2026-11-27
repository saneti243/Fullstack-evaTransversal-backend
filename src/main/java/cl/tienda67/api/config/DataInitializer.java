package cl.tienda67.api.config;

import cl.tienda67.api.model.Producto;
import cl.tienda67.api.model.Rol;
import cl.tienda67.api.model.Usuario;
import cl.tienda67.api.repository.ProductoRepository;
import cl.tienda67.api.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Datos iniciales para poder probar de inmediato. Solo se insertan si las tablas están vacías. */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final ProductoRepository productos;
    private final PasswordEncoder encoder;

    public DataInitializer(UsuarioRepository usuarios, ProductoRepository productos, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.productos = productos;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() == 0) {
            crearUsuario("11111111K", "Admin Tienda67", "admin@duoc.cl", "admin123", Rol.ADMINISTRADOR);
            crearUsuario("22222222K", "Vendedor Tienda67", "vendedor@duoc.cl", "vend123", Rol.VENDEDOR);
            crearUsuario("33333333K", "Cliente Demo", "cliente@gmail.com", "cli123", Rol.CLIENTE);
        }
        if (productos.count() == 0) {
            crearProducto("Audífonos In-Ear Pro", "Tecnología", 19990, 15, "/images/audifonos.jpg",
                    "Audífonos de alta fidelidad con aislamiento de ruido.");
            crearProducto("Zapatillas Retro 1", "Calzado", 89990, 8, "/images/retro 1.jpg",
                    "Diseño clásico urbano de alta resistencia y comodidad.");
            crearProducto("Zapatillas Urbanas Street", "Calzado", 54990, 12, "/images/zapatillas.jpg",
                    "Calzado deportivo ideal para uso diario.");
            crearProducto("Libro Verity", "Libros", 16990, 20, "/images/verity.jpg",
                    "Thriller psicológico bestseller internacional.");
            crearProducto("Edición Especial Requiem", "Coleccionables", 29990, 5, "/images/requiem.jpg",
                    "Artículo de colección edición limitada.");
            crearProducto("Juego de Sábanas Premium", "Hogar", 24990, 10, "/images/sabanas.jpg",
                    "Sábanas suaves de microfibra hipoalergénica.");
        }
    }

    private void crearUsuario(String run, String nombre, String correo, String password, Rol rol) {
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setPassword(encoder.encode(password));
        u.setRegion("Región Metropolitana");
        u.setComuna("Santiago");
        u.setRol(rol);
        usuarios.save(u);
    }

    private void crearProducto(String nombre, String categoria, int precio, int stock, String imagen, String descripcion) {
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setCategoria(categoria);
        p.setPrecio(precio);
        p.setStock(stock);
        p.setImagen(imagen);
        p.setDescripcion(descripcion);
        productos.save(p);
    }
}
