package cl.tienda67.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pruebas de integración de la API completa (controladores + seguridad + servicios + base H2 en memoria).
 * Usan los usuarios sembrados por DataInitializer.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    // ---------- utilidades ----------

    private JsonNode login(String correo, String password) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(cuerpo);
    }

    private String token(String correo, String password) throws Exception {
        return login(correo, password).get("accessToken").asText();
    }

    private static final String PRODUCTO_JSON =
            "{\"nombre\":\"Mouse Gamer\",\"categoria\":\"Tecnología\",\"precio\":15990,\"stock\":5,"
                    + "\"imagen\":\"/images/audifonos.jpg\",\"descripcion\":\"Mouse óptico\"}";

    // ---------- autenticación ----------

    @Test
    void loginCorrectoEntregaTokensYRol() throws Exception {
        JsonNode r = login("admin@duoc.cl", "admin123");
        org.junit.jupiter.api.Assertions.assertFalse(r.get("accessToken").asText().isEmpty());
        org.junit.jupiter.api.Assertions.assertFalse(r.get("refreshToken").asText().isEmpty());
        org.junit.jupiter.api.Assertions.assertEquals("administrador", r.get("usuario").get("rol").asText());
    }

    @Test
    void loginConClaveIncorrectaResponde401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@duoc.cl\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos."));
    }

    @Test
    void registroPublicoSiempreCreaCliente() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana Admin\",\"run\":\"19011022K\",\"correo\":\"ana.admin@duoc.cl\","
                                + "\"password\":\"1234\",\"region\":\"Región Metropolitana\",\"comuna\":\"Santiago\","
                                + "\"rol\":\"administrador\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("cliente"));
    }

    @Test
    void registroConCorreoRepetidoResponde409() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Otro Cliente\",\"run\":\"44444444K\",\"correo\":\"cliente@gmail.com\","
                                + "\"password\":\"1234\",\"region\":\"Región Metropolitana\",\"comuna\":\"Santiago\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.correo").exists());
    }

    @Test
    void registroConDatosInvalidosResponde400() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"A\",\"run\":\"1\",\"correo\":\"x@hotmail.com\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.password").exists());
    }

    @Test
    void refreshRotaTokensYElAnteriorQuedaInvalido() throws Exception {
        String refreshViejo = login("cliente@gmail.com", "cli123").get("refreshToken").asText();

        String cuerpo = mvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshViejo + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", not(emptyString())))
                .andReturn().getResponse().getContentAsString();
        String refreshNuevo = mapper.readTree(cuerpo).get("refreshToken").asText();
        org.junit.jupiter.api.Assertions.assertNotEquals(refreshViejo, refreshNuevo);

        // Reusar el token anterior es rechazado
        mvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshViejo + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevocaElRefreshToken() throws Exception {
        String refresh = login("vendedor@duoc.cl", "vend123").get("refreshToken").asText();
        mvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meDevuelvePerfilConTokenValido() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token("cliente@gmail.com", "cli123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("cliente@gmail.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void tokenAlteradoOSinTokenResponde401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
        String valido = token("cliente@gmail.com", "cli123");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + valido + "x"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- productos y roles ----------

    @Test
    void catalogoEsPublico() throws Exception {
        mvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(6)));
    }

    @Test
    void crearProductoSinTokenResponde401YComoClienteResponde403() throws Exception {
        mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(PRODUCTO_JSON))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + token("cliente@gmail.com", "cli123"))
                        .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void crudDeProductosConRoles() throws Exception {
        String vendedor = "Bearer " + token("vendedor@duoc.cl", "vend123");
        String admin = "Bearer " + token("admin@duoc.cl", "admin123");

        // CREATE (vendedor)
        String creado = mvc.perform(post("/api/productos").header("Authorization", vendedor)
                        .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(creado).get("id").asLong();

        // READ
        mvc.perform(get("/api/productos/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Mouse Gamer"));

        // UPDATE (vendedor)
        mvc.perform(put("/api/productos/" + id).header("Authorization", vendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PRODUCTO_JSON.replace("15990", "17990")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precio").value(17990));

        // DELETE: el vendedor NO puede, el administrador sí
        mvc.perform(delete("/api/productos/" + id).header("Authorization", vendedor))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/productos/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/productos/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void productoInvalidoResponde400() throws Exception {
        mvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + token("admin@duoc.cl", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"ab\",\"categoria\":\"\",\"precio\":0,\"stock\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.precio").exists());
    }

    // ---------- usuarios (solo administrador) ----------

    @Test
    void usuariosSoloAccesiblesParaAdministrador() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token("cliente@gmail.com", "cli123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token("vendedor@duoc.cl", "vend123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token("admin@duoc.cl", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void adminPuedeCrearEditarYEliminarUsuarios() throws Exception {
        String admin = "Bearer " + token("admin@duoc.cl", "admin123");
        String json = "{\"nombre\":\"Nuevo Vendedor\",\"run\":\"55555555K\",\"correo\":\"nuevo.vendedor@duoc.cl\","
                + "\"password\":\"abcd\",\"rol\":\"vendedor\"}";

        String creado = mvc.perform(post("/api/usuarios").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("vendedor"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(creado).get("id").asLong();

        // Editar sin enviar contraseña: se conserva la actual
        mvc.perform(put("/api/usuarios/" + id).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Nuevo Vendedor 2\",\"run\":\"55555555K\","
                                + "\"correo\":\"nuevo.vendedor@duoc.cl\",\"rol\":\"cliente\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("cliente"));
        login("nuevo.vendedor@duoc.cl", "abcd");

        mvc.perform(delete("/api/usuarios/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminNoPuedeEliminarSuPropiaCuenta() throws Exception {
        JsonNode sesion = login("admin@duoc.cl", "admin123");
        long idAdmin = sesion.get("usuario").get("id").asLong();
        mvc.perform(delete("/api/usuarios/" + idAdmin)
                        .header("Authorization", "Bearer " + sesion.get("accessToken").asText()))
                .andExpect(status().isConflict());
    }

    // ---------- pedidos (lógica de negocio) ----------

    @Test
    void pedidoDescuentaStockYCalculaTotalEnElServidor() throws Exception {
        String admin = "Bearer " + token("admin@duoc.cl", "admin123");
        String cliente = "Bearer " + token("cliente@gmail.com", "cli123");

        String prod = mvc.perform(post("/api/productos").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Producto Prueba\",\"categoria\":\"Hogar\",\"precio\":1000,\"stock\":5}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(prod).get("id").asLong();

        mvc.perform(post("/api/pedidos").header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Cliente Demo\",\"direccion\":\"Av. Providencia 1234\","
                                + "\"items\":[{\"productoId\":" + id + ",\"cantidad\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(2000))
                .andExpect(jsonPath("$.items", hasSize(1)));

        mvc.perform(get("/api/productos/" + id)).andExpect(jsonPath("$.stock").value(3));

        // Stock insuficiente -> 409 y el stock no cambia
        mvc.perform(post("/api/pedidos").header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Cliente Demo\",\"direccion\":\"Av. Providencia 1234\","
                                + "\"items\":[{\"productoId\":" + id + ",\"cantidad\":10}]}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/productos/" + id)).andExpect(jsonPath("$.stock").value(3));
    }

    @Test
    void pedidoRequiereSesionYListadoGeneralSoloPersonal() throws Exception {
        mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X Y Z\",\"direccion\":\"Calle 12345\",\"items\":[{\"productoId\":1,\"cantidad\":1}]}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/pedidos").header("Authorization", "Bearer " + token("cliente@gmail.com", "cli123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/pedidos").header("Authorization", "Bearer " + token("vendedor@duoc.cl", "vend123")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/pedidos/mis-pedidos").header("Authorization", "Bearer " + token("cliente@gmail.com", "cli123")))
                .andExpect(status().isOk());
    }
}
