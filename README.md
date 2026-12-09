# Cappucare Backend

API REST para el control de inventario de insumos médicos. Incluye autenticación
JWT, catálogo de productos, movimientos atómicos de stock y un panel web de
administración servido desde el mismo proyecto.

## Stack

- **Java 17** + **Spring Boot 3.3.4** (Maven)
- **Spring Web**, **Spring Data JPA**, **Spring Security**
- **PostgreSQL** en producción y **H2 en memoria** en local
- Panel web estático (`src/main/resources/static/index.html`) con auto-refresco cada 2 s

## Arranque local (sin PostgreSQL)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

El perfil `local` usa H2 en memoria y, sobre una base vacía, siembra:

- **30 insumos** base (`CAP-201` a `CAP-230`).
- **3 movimientos** de demostración.
- Usuarios **`admin/admin123`** y **`trabajador/trabajador123`**
  (definidos en `src/main/resources/application-local.properties`).

El panel web queda en `http://localhost:8080/` y pide login con cualquier usuario
activo.

> La siembra es idempotente por base vacía: si ya existen productos no se
> vuelven a insertar, y los movimientos de ejemplo solo se crean junto con el
> catálogo inicial. Los usuarios sí se crean/actualizan según `app.seed.*`.

## Pruebas

```bash
mvn test
```

Incluye pruebas unitarias de `ProductoService`, `MovimientoService` y
`JwtService`.

## Despliegue en Railway

Variables de entorno:

| Variable | Uso |
| --- | --- |
| `DATABASE_URL` | Cadena de PostgreSQL que inyecta Railway. También se aceptan `SPRING_DATASOURCE_URL` y `JDBC_DATABASE_URL`. Si no hay ninguna, se usa H2. |
| `PORT` | Puerto HTTP (Railway lo inyecta). |
| `JWT_SECRET` | **Imprescindible en producción.** Mínimo 32 caracteres. Si falta, se genera un secreto aleatorio por proceso y los tokens dejan de valer al reiniciar. |
| `APP_ADMIN_USER` | Usuario admin (por defecto `admin`). |
| `APP_ADMIN_PASS` | **Imprescindible.** Contraseña del admin. Si el admin ya existe y esta variable cambia, la contraseña se rota al arrancar. Si falta y el admin no existe, se genera una contraseña aleatoria que se imprime **una sola vez** en el log. |
| `APP_ADMIN_NOMBRE` | Nombre visible del admin (por defecto `Administrador Cappucare`). |
| `APP_WORKER1_USER`, `APP_WORKER1_PASS`, `APP_WORKER1_NOMBRE` | Trabajador opcional. Si no se configuran, no se crea. |
| `APP_WORKER2_USER`, `APP_WORKER2_PASS`, `APP_WORKER2_NOMBRE` | Segundo trabajador opcional. |

Tras el primer despliegue, cambia cualquier credencial de ejemplo (`admin123`,
`trabajador123`) usando las variables anteriores. No dejes el repositorio público con
credenciales por defecto.

## Contrato de la API

Todas las rutas cuelgan de `/api`.

| Método | Endpoint | Rol | Descripción |
| :---: | :--- | :---: | :--- |
| `POST` | `/auth/login` | Público | Devuelve `{ token, username, nombre, rol }`. |
| `GET` | `/productos` | Público | Catálogo completo de solo lectura. |
| `GET` | `/productos/{id}` | Público | Detalle de un insumo. |
| `POST` | `/productos` | `ADMIN` | Crea un insumo (`201`). |
| `PUT` | `/productos/{id}` | `ADMIN` | Edita un insumo; **no** modifica el stock. |
| `DELETE` | `/productos/{id}` | `ADMIN` | Elimina un insumo (`204`). |
| `GET` | `/movimientos` | `ADMIN`, `TRABAJADOR` | `ADMIN` ve todo; `TRABAJADOR` solo sus movimientos. |
| `POST` | `/movimientos` | `ADMIN`, `TRABAJADOR` | Registra ingreso/salida (`201` nuevo, `200` duplicado idempotente). |
| `GET` | `/usuarios` | `ADMIN` | Lista usuarios (sin hash de contraseña). |
| `POST` | `/usuarios` | `ADMIN` | Crea un usuario (`201`; `409` si el username ya existe). |

### Movimientos

- `productoId` (obligatorio, máx. 30), `tipo` (`INGRESO`/`SALIDA`) y `cantidad`
  (entero positivo, máx. 1.000.000).
- `motivo` obligatorio (3 a 500 caracteres).
- `fechaHora` opcional; si falta se usa la hora del servidor.
- `usuarioResponsable` opcional: un `ADMIN` puede indicar el operario; un
  `TRABAJADOR` siempre queda asociado a su propio usuario autenticado.
- `clienteUuid` opcional (UUID): idempotencia. Un reenvío con el mismo UUID
  devuelve `200` con el movimiento original y **no** vuelve a tocar el stock.
- Una `SALIDA` reduce stock y falla con `400` si no hay suficiente; la
  transacción revierte el movimiento y el descuento.

### Errores

`400` validación/stock insuficiente, `401` sin token o token inválido/expirado,
`403` sin permisos, `404` recurso no encontrado y `409` conflicto de
concurrencia o username duplicado.

## Seguridad y datos

- Contraseñas con **BCrypt**; sesiones **stateless** con JWT.
- El filtro JWT valida en cada petición que el usuario siga existiendo y esté
  activo, por lo que desactivar un usuario invalida sus tokens.
- El catálogo (`GET /productos`) es público para permitir la consulta desde el
  panel y la app; toda escritura requiere `ADMIN`.
- El historial de movimientos y la gestión de usuarios requieren token.
- El pool de conexiones usa **HikariCP** (máximo 10 conexiones).
- `spring.jpa.hibernate.ddl-auto=update`: no hay migraciones versionadas
  (Flyway/Liquibase) en el proyecto; para cambios de esquema sensibles conviene
  añadirlas.
- No hay configuración CORS: el panel se sirve desde el mismo origen que la API.

## Estructura

```
src/main/java/com/cappucare/backend/
├── config/       # DataLoader, DataSourceConfig
├── controller/   # Auth, Producto, Movimiento, Usuario
├── dto/          # Requests/Responses
├── exception/    # Manejo global de errores
├── model/        # Entidades JPA
├── repository/   # Repositorios Spring Data
├── security/     # JWT, filtro y SecurityConfig
└── service/      # Lógica de productos y movimientos
```
