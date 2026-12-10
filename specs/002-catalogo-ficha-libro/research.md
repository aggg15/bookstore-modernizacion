# Investigación (fase 0): Catálogo · Ficha de libro

Cada punto: decisión, motivo y alternativas descartadas.

## R1 · Cálculo y redondeo de importes (P04, RULE-001, RULE-002, RULE-026)

- **Decisión**: `precioVenta = (listPrice − listPrice × discount / 100).setScale(2, HALF_UP)` con
  `BigDecimal` en un único componente, `CalculadoraPrecios`, que crea 001 en
  `bookstore.catalogo.precio` porque sus listados también muestran el precio (D06); 002 le añade
  `ahorro = listPrice − precioVenta`. El
  descuento nulo cuenta como 0. Moneda fija: EUR.
- **Motivo**: el cliente ve el mismo precio que luego se usará en el carrito (propuesta a 003), y las
  líneas y el total cuadran. Comprobado con la semilla: 30 × (1 − 0,111) = 26,67; 145 × (1 − 0,565) =
  63,075 → 63,08; 70,35 × (1 − 0,216) = 55,1544 → 55,15.
- **Descartado**: redondear solo al mostrar (es el defecto de RULE-005); `HALF_EVEN` (el legacy lo usa
  por defecto en JSTL, pero 63,075 en binario se mostraba 63,08, y HALF_UP lo reproduce sobre el valor
  exacto; HALF_EVEN daría 63,08 también aquí pero 0,125 → 0,12, menos intuitivo para el cliente).

## R2 · Formato en la interfaz (RULE-026)

- **Decisión**: `Intl.NumberFormat('es-ES', { style: 'currency', currency: 'EUR', useGrouping: 'always' })`
  para importes y `Intl.NumberFormat('es-ES', { maximumFractionDigits: 2 })` + « %» para el descuento.
  El backend devuelve los importes como cadenas decimales («26.67») para no pasar por `number`.
- **Motivo**: en `es-ES`, sin `useGrouping: 'always'`, los números de 4 cifras no llevan separador de
  miles («1234,50 €»); la especificación pide «1.234,50 €».
- **Descartado**: formatear en el backend (mezcla presentación y API); enviar `number` en JSON (pierde
  la escala: 26.60 → 26.6).

## R3 · Valoración (RULE-006, RULE-011)

- **Decisión**: tabla `valoracion (libro_id, usuario_id, valor, actualizada_en)` con clave única
  `(libro_id, usuario_id)` y `CHECK (valor BETWEEN 1 AND 5)`. Votar hace *upsert*. La media se calcula
  al leer (`AVG`), redondeada a 1 decimal HALF_UP, junto al número de votos. La columna heredada
  `book.rating` (nula en los 60 libros) no se usa.
- **Descartado**: guardar la media en el libro (repetiría el defecto de la semisuma y exigiría
  bloquear la fila del libro en cada voto).

## R4 · Restricciones de datos del libro (RULE-013, RULE-014)

- **Decisión** (actualizada con D07): la migración V1 de 001 normaliza el ISBN con `trim` y declara
  ISBN único, precio de lista ≥ 0 y descuento entre 0 y 100. 002 no añade ninguna migración para
  esto (sin `V11`); solo lo prueba, porque RULE-014 es una P0 de 002.
- **Comprobado en la semilla**: los 60 ISBN son distintos tras el `trim`, todos los descuentos están
  entre 1,25 y 56,5 y ningún precio es negativo, así que las restricciones no rompen la migración.
- **Prueba**: `RestriccionesLibroIT` intenta insertar un ISBN duplicado, un precio −5 y un descuento
  120, y espera el rechazo de la base de datos (RULE-014).

## R5 · Autor del comentario y límites entre módulos (RULE-012, principio II)

- **Decisión**: `comentario.autor_id bigint NULL`, sin clave foránea hacia la tabla de usuarios de
  004: entre módulos se referencia por identificador. Los 88 comentarios migrados quedan con
  `autor_id` nulo. El identificador del usuario lo da Spring Security (principal autenticado).
- **Descartado**: clave foránea a `usuario` (acopla `catalogo` a `identidad` y obliga a ordenar las
  migraciones V10 después de V30).

## R6 · Seguridad de las operaciones (RULE-010, RULE-018)

- **Decisión**: `GET /api/catalogo/libros/**` público; `POST .../comentarios` y `PUT .../valoracion`
  autenticados, con CSRF (cookie + cabecera, como configure 001). No existe ninguna operación de
  escritura sobre reseñas: Spring responde 405 a un usuario autenticado y 401/403 a un visitante.
- **Prueba**: `PermisosFichaIT` (RULE-010: comentar y valorar sin sesión → 401 y nada guardado;
  RULE-018: POST/PUT/DELETE sobre reseñas → nunca 2xx, con visitante, cliente y administrador).

## R7 · Paginación y orden (RULE-030, RULE-031)

- **Decisión**: comentarios `addedOn ASC, id ASC`, 10 por página; reseñas `addedOn DESC, id DESC`, 5 por
  página; autores sin paginar por nombre. Parámetros `pagina` (desde 0) y `tamano` (máximo 50).
- **Motivo**: es el orden de `pwu5` y `pwu16`; el `id` desempata fechas iguales.

## R8 · Libro inexistente e identificadores no válidos (FR-010)

- **Decisión** (alineada con R8 de 001): la API responde 404 `problem+json` si el libro no existe y 400
  si el identificador no es numérico, sin detalles internos en ninguno de los dos casos. La interfaz
  muestra en ambos casos «Libro no encontrado» (`not-found.tsx`), como pide el caso límite de la
  especificación.
