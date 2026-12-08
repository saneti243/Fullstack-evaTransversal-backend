# Tienda67 – Backend (Spring Boot)

API REST de la tienda online **Tienda67** · DSY1104 Desarrollo Fullstack II · Evaluación Final Transversal.
Se integra con el frontend React: <https://github.com/saneti243/Fullstack-eva3-front>

## Tecnologías
Java 17 · Spring Boot 3.3 · Spring Web · Spring Data JPA · Spring Security · JWT (jjwt) · Bean Validation ·
Swagger/OpenAPI (springdoc) · H2 (por defecto) o MySQL · JUnit 5 + MockMvc.

## Requisitos
- JDK 17 o superior
- Maven 3.9+ (o usar tu IDE: IntelliJ / VS Code / STS)
- (Opcional) MySQL 8 si quieres usar el perfil `mysql`

## Ejecutar
```bash
mvn spring-boot:run
```
La API queda en <http://localhost:8080>.

| Recurso | URL |
|---|---|
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| Consola H2 (solo desarrollo) | <http://localhost:8080/h2-console> · JDBC `jdbc:h2:file:./data/tienda67` · usuario `sa` · clave `tienda67` |

### Usar MySQL en vez de H2
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```
Variables opcionales: `DB_URL`, `DB_USER`, `DB_PASSWORD`. La base `tienda67` se crea sola.

### Variables de entorno
| Variable | Descripción | Por defecto |
|---|---|---|
| `JWT_SECRET` | Secreto de firma JWT (mínimo 32 caracteres) | clave de desarrollo |
| `CORS_ORIGINS` | Orígenes permitidos separados por coma | `http://localhost:3000` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a la base de datos | H2 en archivo |

> En producción **siempre** define `JWT_SECRET` y cambia la clave de la base de datos.

## Usuarios de prueba (se crean al iniciar)
| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@duoc.cl` | `admin123` |
| Vendedor | `vendedor@duoc.cl` | `vend123` |
| Cliente | `cliente@gmail.com` | `cli123` |

También se cargan 6 productos de ejemplo.

## Matriz de permisos
| Endpoint | Público | Cliente | Vendedor | Administrador |
|---|:-:|:-:|:-:|:-:|
| `POST /api/auth/register`, `login`, `refresh`, `logout` | ✅ | ✅ | ✅ | ✅ |
| `GET /api/auth/me` | ❌ | ✅ | ✅ | ✅ |
| `GET /api/productos`, `GET /api/productos/{id}` | ✅ | ✅ | ✅ | ✅ |
| `POST`/`PUT /api/productos` | ❌ | ❌ | ✅ | ✅ |
| `DELETE /api/productos/{id}` | ❌ | ❌ | ❌ | ✅ |
| `/api/usuarios/**` (CRUD) | ❌ | ❌ | ❌ | ✅ |
| `POST /api/pedidos`, `GET /api/pedidos/mis-pedidos`, `GET /api/pedidos/{id}` (propios) | ❌ | ✅ | ✅ | ✅ |
| `GET /api/pedidos` (todos) | ❌ | ❌ | ✅ | ✅ |

## Seguridad (resumen)
- Contraseñas guardadas con **BCrypt**; nunca se devuelven en las respuestas.
- **Access token JWT** (firmado con HMAC; con la clave por defecto de 65 bytes la librería usa HS512; 15 min) con subject = correo y claim `rol`. Se valida firma, emisor y expiración.
- **Refresh token** opaco (7 días), guardado como hash SHA-256, con **rotación** y detección de reutilización.
- El rol se vuelve a leer de la base en cada petición: cambios de rol o eliminación de usuarios aplican al instante.
- El registro público siempre crea `CLIENTE`; los roles de personal los asigna un administrador.
- Respuestas 401 (sin sesión) y 403 (sin permiso) en JSON; CORS limitado al frontend.
- El total del pedido y el descuento de stock se calculan **en el servidor** (con bloqueo de filas para evitar sobreventa). Los datos de tarjeta nunca se envían ni se guardan.

## Probar en Swagger
1. Abre <http://localhost:8080/swagger-ui.html>.
2. En `POST /api/auth/login` → **Try it out** → cuerpo `{"correo":"admin@duoc.cl","password":"admin123"}` → **Execute**.
3. Copia **solo** el valor de `accessToken`: desde `eyJ...` hasta antes de la comilla de cierre. No copies la comilla, la coma ni el campo `refreshToken` que viene después. Un truco: haz doble clic sobre el token en la respuesta.
4. Botón **Authorize** (arriba a la derecha) → pega el token **sin** la palabra `Bearer` → **Authorize** → **Close**.
5. Prueba `POST /api/productos`, `PUT`, `DELETE`, `GET /api/usuarios`, etc.
6. Para cambiar de usuario: **Authorize** → **Logout** → pega el nuevo token.

El token de acceso dura 15 minutos; si aparece 401, vuelve a hacer login y repite el paso de Authorize.

### Evidencias útiles para el informe
| Qué mostrar | Cómo |
|---|---|
| 200 con sesión | Authorize con admin → `GET /api/usuarios` |
| 401 sin sesión | Authorize → Logout → `GET /api/usuarios` |
| 403 sin permiso | Authorize con `cliente@gmail.com` → `GET /api/usuarios` |
| Regla de roles | Con `vendedor@duoc.cl`: `DELETE /api/productos/{id}` da 403; con admin da 204 |

## Solución de problemas
| Problema | Causa y solución |
|---|---|
| 401 en Swagger aunque pegaste el token | El token se copió con texto de más (comilla, coma o `refreshToken`) o ya expiró (15 min). Genera uno nuevo y copia solo el valor de `accessToken` |
| 403 en un endpoint | La sesión es válida pero el rol no alcanza. Revisa la matriz de permisos |
| Error CORS desde el frontend | El frontend debe correr en `http://localhost:3000` o define `CORS_ORIGINS` |
| `Address already in use` | Otro programa usa el puerto 8080. Ciérralo o ejecuta con `--server.port=8081` |
| `app.jwt.secret debe tener al menos 32 caracteres` | La variable `JWT_SECRET` es demasiado corta |
| Quieres reiniciar los datos | Detén el backend y borra la carpeta `data/` (H2); se recrean usuarios y productos de ejemplo |

Para ver por qué se rechazó un token, revisa la consola del backend: el filtro JWT registra una línea `JWT rechazado en <método> <ruta>: <motivo>`.

## Pruebas
```bash
mvn test
```
`ApiIntegrationTest` levanta la aplicación completa con H2 en memoria y verifica login, refresh con rotación, logout,
roles (401/403), CRUD de productos y usuarios y la lógica de pedidos (stock y total).

## Estructura
```
src/main/java/cl/tienda67/api
├── config/       SecurityConfig, OpenApiConfig, DataInitializer
├── security/     JwtService, JwtAuthenticationFilter
├── controller/   Auth, Producto, Usuario, Pedido
├── service/      lógica de negocio
├── model/        entidades JPA
├── repository/   Spring Data
├── dto/          objetos de entrada/salida con validaciones
└── exception/    ApiException + GlobalExceptionHandler
```
