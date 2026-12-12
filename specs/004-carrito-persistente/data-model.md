# Data Model: Carrito persistente (004)

Migración `V30__identidad_y_carrito_persistente.sql` (rango V30–V39, R10). No carga datos: las
cuentas de prueba las crea la aplicación al arrancar (R4), y no se migra ninguna cuenta del legacy
(D15).

## usuario (nueva)

| Columna | Tipo | Reglas |
|---|---|---|
| `id` | `bigint` identidad | PK |
| `nombre_usuario` | `varchar(50)` | `not null`, `unique`; 1–50 caracteres |
| `contrasena_hash` | `varchar(100)` | `not null`; `{bcrypt}…` (R4); nunca la contraseña |
| `intentos_fallidos` | `integer` | `not null default 0`, `>= 0` (FR-011) |
| `bloqueado_hasta` | `timestamptz` | nulo si no está bloqueada (FR-011) |
| `creado_en` | `timestamptz` | `not null default now()` |

Solo hay cuentas de cliente: no hay roles ni grupos (FR-005, D15).

## sesion (nueva)

| Columna | Tipo | Reglas |
|---|---|---|
| `id` | `bigint` identidad | PK |
| `token_hash` | `char(64)` | `not null`, `unique`; SHA-256 de la cookie `SESION` (R3) |
| `usuario_id` | `bigint` | `not null`, FK → `usuario(id)` `on delete cascade` |
| `creada_en` | `timestamptz` | `not null default now()` |
| `ultimo_uso` | `timestamptz` | `not null default now()`; caduca tras 30 min sin uso (FR-009) |

**Estados:** activa → cerrada (borrada al cerrar sesión, al caducar por inactividad o al iniciar sesión
con otra cuenta en el mismo navegador). No hay estado intermedio.

## carrito (de 003, ampliada)

| Columna | Cambio | Reglas |
|---|---|---|
| `propietario_hash` | pasa a admitir nulos | `unique` (ya lo era); SHA-256 de `CARRITO` en los carritos de visitante |
| `usuario_id` | nueva | `bigint`, `unique`, FK → `usuario(id)` `on delete cascade` |
| `actualizado_en` | nueva | `timestamptz not null default now()`; se renueva en cada cambio (R2) |
| — | `check` nueva | `(propietario_hash is null) <> (usuario_id is null)`: el carrito es de un visitante **o** de una cuenta (R5) |

- **Un carrito por propietario (RULE-019):** lo garantizan los dos `unique`.
- **Caducidad (FR-003):** un carrito de visitante con `actualizado_en < now() - 30 días` se trata como
  inexistente y se borra (R2). Los de cuenta no caducan.

## linea_carrito (de 003, sin cambios)

La combinación (R6) mueve o suma líneas y respeta las restricciones de 003: cantidad 1–99,
`unique (carrito_id, libro_id)`, y 50 líneas como mucho, que comprueba el servicio.

## Referencias de 002 (V10)

- `valoracion.usuario_id` → FK `usuario(id)` `on delete cascade`.
- `comentario.autor_id` → FK `usuario(id)` `on delete set null`. Los comentarios del legacy no tienen
  autor.

Se añaden aquí por el orden de Flyway (R10).

## Objetos de la aplicación

- **`Cliente(id, nombreUsuario)`** (`comun.identidad`): el principal del contexto de seguridad cuando
  hay sesión.
- **`Propietario`** (`carrito`): `Visitante(hash)` o `Cuenta(usuarioId)` (R5).
- **`ResultadoSesion(usuario, carrito, avisos)`**: respuesta de iniciar sesión. `avisos` es una lista
  de textos del tipo «Del libro X solo caben 99 unidades: no se han pasado 3» (FR-007).
