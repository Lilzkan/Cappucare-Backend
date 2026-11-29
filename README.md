# Cappucare Backend

API REST Spring Boot para el control de inventario de insumos médicos.

## Arranque local (sin PostgreSQL)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

El perfil `local` usa H2 en memoria, siembra 30 insumos y crea los usuarios
`admin/admin123`, `trabajador/work123` y el segundo trabajador del archivo
`application-local.properties`.

## Despliegue en Railway

Variables de entorno obligatorias/recomendadas:

| Variable | Uso |
| --- | --- |
| `DATABASE_URL` | Cadena JDBC de PostgreSQL (Railway la inyecta automáticamente). Si falta, se usa H2. |
| `PORT` | Puerto HTTP (Railway lo inyecta). |
| `JWT_SECRET` | **Imprescindible.** Mínimo 32 caracteres, aleatorio y largo. Si falta se genera uno temporal por proceso y los tokens dejan de valer al reiniciar. |
| `APP_ADMIN_PASS` | **Imprescindible.** Contraseña del admin. Si el admin ya existe y esta variable cambia, la contraseña se rota en el arranque. Si falta y el admin no existe, se genera una contraseña aleatoria que se imprime **una sola vez** en el log. |
| `APP_ADMIN_USER`, `APP_ADMIN_NOMBRE` | Opcionales (default `admin`, `Administrador Cappucare`). |
| `APP_WORKER1_USER`, `APP_WORKER1_PASS`, `APP_WORKER1_NOMBRE` | Opcionales. Si no se configuran, no se crea el trabajador. |
| `APP_WORKER2_USER`, `APP_WORKER2_PASS`, `APP_WORKER2_NOMBRE` | Opcionales. Igual que el anterior. |

Tras el primer despliegue con `APP_ADMIN_PASS`, **borra la contraseña vieja
`admin123`** rotándola con esa variable. No dejes el repositorio público con
credenciales por defecto.

El panel web queda en `/` y pide login con cualquier usuario válido.

## Contrato de la API

- `POST /api/auth/login` → `{ token, username, nombre, rol }`.
- `GET /api/productos` → catálogo público de solo lectura.
- `POST|PUT|DELETE /api/productos` → solo `ADMIN`. El stock **no** se edita
  por PUT: se modifica únicamente mediante movimientos.
- `POST /api/movimientos` → `ADMIN` o `TRABAJADOR`.
  - Campo opcional `clienteUuid` (UUID v4): idempotencia. Un reenvío con el
    mismo UUID devuelve `200` con el movimiento original y **no** vuelve a
    tocar el stock. Un movimiento nuevo devuelve `201`.
  - `cantidad` debe ser positiva. `SALIDA` reduce stock y falla con `400` si
    no hay suficiente; la transacción revierte el movimiento.
  - `ADMIN` puede indicar `usuarioResponsable` (por ejemplo, el nombre del
    operario en el simulador). Un `TRABAJADOR` siempre queda atribuido al
    nombre de su JWT.
- `GET /api/movimientos` → requiere token. `ADMIN` ve todos; `TRABAJADOR` solo
  los suyos.
- `GET /api/usuarios` → solo `ADMIN`.

Errores: `400` validación/stock, `401` sin token o token inválido, `403` sin
permisos, `404` no encontrado, `409` conflicto de concurrencia/UUID.
