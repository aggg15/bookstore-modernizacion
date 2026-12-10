# Coordinación · siguientes pasos de `abcb5-ua`

Documento de traspaso de `aggg15` para `abcb5-ua` y para el agente de IA con el que trabaje. Su
objetivo es que los dos sigamos el mismo proceso. Si eres un agente de IA, lee primero `CLAUDE.md`
(manda sobre este documento), luego `.specify/memory/constitution.md` y después este fichero.

- **Estado a fecha de:** 2026-12-10, con la constitución 1.0.0 ratificada e integrada (#15), el
  reparto de #17 acordado y 001 planificada en la rama `001-catalogo-navegacion`.
- **Actualización:** este fichero no es una fuente de verdad. Cuando cambie el estado, se actualiza
  en una PR o se borra. Si contradice `CLAUDE.md`, la constitución o lo que diga GitHub (issues y
  PR), se sigue a estos y se avisa a `aggg15`.

## Dónde estamos

- **F0 · Preparación (#8).** Hecha, salvo los nombres académicos, el número de grupo y las fechas.
- **F1 · Análisis (#1).** Cerrada (`v0-analisis`).
- **F2 · Constitución (#9).** Ratificada el 2026-12-10 e integrada en `main`, junto con #16 (Node 24)
  y #17 (reparto).
- **001** (`aggg15`, #2):
  - spec aclarada (etiqueta `001-clarify`);
  - plan, investigación, modelo de datos, **contrato OpenAPI** y guía de validación en
    `specs/001-catalogo-navegacion/`.
  - Decisiones nuevas en `docs/decisiones.md`: D06 (redondeo), D07 (migración), D08 (CSRF y
    errores), D09 (integrar el mismo día), D10 (Next.js), D11 (compose) y D12 (versiones).
- **002** (tuya, #18): hasta `/speckit-analyze`, pendiente de que `aggg15` la revise.
- **Frontend base** (tuyo, #19): CI en verde. Hay que cambiar su base (ver tarea A).

## Tus tareas ahora (001)

El reparto detallado está en la sección «Reparto de 001» de
`specs/001-catalogo-navegacion/plan.md`.

### A. Cambiar la base de #19

`000-constitucion` ya está integrada, así que la base de #19 tiene que ser `001-catalogo-navegacion`:

1. `git fetch`;
2. rebasa `001-base-frontend` sobre `origin/001-catalogo-navegacion`;
3. `gh pr edit 19 --base 001-catalogo-navegacion`.

`aggg15` la revisa e integra en la rama de 001.

### B. Pantallas de 001 contra el contrato

Lo propusiste en #17 y queda asignado a ti. Trabaja en `001-base-frontend` o en otra rama que salga
de ella, siempre con PR hacia `001-catalogo-navegacion`.

- **Contrato:** `specs/001-catalogo-navegacion/contracts/catalogo.openapi.yaml`. Cinco `GET` bajo
  `/api/catalogo`, con estos formatos:
  - `LibroResumen`: `id`, `titulo`, `autores[{id, nombre}]`, `precioVenta` (cadena con 2
    decimales), `moneda` y `miniatura`;
  - `Pagina` / `Problema`: los mismos esquemas que en tu contrato de 002.
- **Rutas** (FR-019 y R11 de `research.md`):
  - `/`: portada con el árbol de categorías y los destacados;
  - `/categorias/[id]?pagina=N`: categoría con sus libros y relacionadas;
  - `/buscar?q=…&pagina=N`: búsqueda.

  En la dirección la página empieza en 1; en la API, en 0.
- **Qué cubrir:**
  - FR-001 a FR-011 y FR-017 a FR-019 de la spec;
  - estados de carga, error y vacío;
  - «Categoría no encontrada» con 404.
- **Datos simulados:** usa los valores reales de los ejemplos del contrato y de `quickstart.md`, por
  ejemplo «Art» con 6 libros y 3 relacionadas, «Collage Unleashed» a 25.22 o
  `q=mcmorrough` → 26.67.
- **Imágenes:** las 120 imágenes llegan a `frontend/public/imagenes/libros/` con
  `tools/copiar-portadas.sh`, que hace `aggg15`. Mientras tanto, usa un marcador; el caso «libro sin
  miniatura» ya lo pide la spec.

### C. `compose.yaml`, `.env.example` y proxy

En cuanto `aggg15` suba `backend/Dockerfile`; te avisará en #2.

- **Proxy:** `/api` → backend:8080 y `/` → frontend:3000.
- **Base de datos:** `postgres:18.7-alpine3.25` con volumen.
- **Salud:** comprobaciones con `GET /actuator/health` (backend) y la de tu `Dockerfile` (frontend).
- **Variables del backend:** `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y
  `SPRING_DATASOURCE_PASSWORD`. Solo `.env.example` va en Git.
- **CI:** el paso que arranca compose para los recorridos Playwright.

### D. Recorrido Playwright de Catálogo

Portada → «Arts & Entertainment» → «Art» → ficha (002), y búsqueda «caravaggio».

- axe y los tres anchos.
- Cada prueba de regla lleva su `RULE-xxx` en el nombre (por ejemplo `test('RULE-028 …')`).

### E. Ajustar 002 (#18) a lo que fija 001

- **Paquete base:** `bookstore`. El módulo es `bookstore.catalogo`.
- **`CalculadoraPrecios`:** la crea 001 en `bookstore.catalogo.precio`, con el precio de venta
  (RULE-001, D06). 002 la amplía con el ahorro (RULE-002) y no crea otra (R3 de `research.md`).
- **V11 no hace falta:** V1 de 001 ya trae las restricciones de RULE-014 (D07).
- **Tablas:** `comentario` y `resena_editorial` las crea y carga 001 con tus nombres de columna.
  - Las fechas del legacy se interpretan en `Europe/Madrid`. Si 002 necesita otra cosa, dilo antes
    de que se integre V2.
- **`BOOK_RELATED_BOOK`** (libros relacionados) no se migra. Si 002 lo necesita, avisa.

### F. Revisar el plan de 001

Comenta `plan.md`, `research.md`, `data-model.md` y el contrato en la PR de 001 (borrador).
Si algo del contrato no te sirve para las pantallas, dilo antes de que `aggg15` implemente el backend.

## Después

- **004** empieza cuando exista la etiqueta `003-clarify` (`aggg15` te avisa).
  - Reglas P0: RULE-019 y RULE-022.
  - Decisiones: P02, P03 y P05.
  - Cambios intencionados según `docs/memoria.md` §2.3:
    - el carrito sobrevive a la sesión;
    - un visitante puede comprar con su identificador.
  - Seguridad: no migrar cuentas del legacy, hash adaptativo y el carrito solo lo ve su dueño.
  - Migraciones V30–V39.
- **F6:** la lideras tú (#10).
- **F7:** apartados comunes de la memoria (#11).
- **Revisión de 001 y 003:** lees el diff, pruebas al menos un escenario y apruebas por escrito.
  Integra quien tenga la aprobación, el mismo día (D09).

## Pendiente de F0 que es tuyo (#8)

- Comprobar que tienes el plugin `code-modernization` y que `/speckit-specify` aparece en Claude
  Code. Después, marcarlo en la #8.
- Entre los dos: nombres académicos, número de grupo y fechas objetivo (apartado 6 del plan; la
  fecha de entrega está en Moodle).

## Convenciones que tu agente debe respetar

Ya están en `CLAUDE.md` y en la constitución. Se repiten aquí porque son las que más fallan:

- **Legacy:** `legacy/BookStore` es de solo lectura. Para ejecutar el legacy, usa una copia aparte.
  Las pruebas que borran o cambian datos van en una instancia desechable (por ejemplo, en
  `http://localhost:8089` con su propio `docker compose -p …`), nunca en la de 8088.
  `docs/evidencias/revision-p0-001-003/` tiene un cliente HTTP reutilizable para esto.
- **Credenciales:** nunca se reproducen las del legacy, ni en documentos, ni en commits, ni en
  comentarios.
- **Commits:** pequeños y con la especificación y la tarea, por ejemplo
  `feat(002): calcular el precio de venta (T012)`. **Sin** `Co-Authored-By: Claude` ni «Generated
  with Claude Code», ni en commits ni en PR.
- **Spec Kit:** no ejecutar `specify init`. En `tasks.md`, las pruebas de cada regla P0 van antes de
  su implementación, y cada prueba lleva `RULE-xxx` en su nombre visible.
- **Pruebas:** no registrar como ejecutadas pruebas que no se han ejecutado. Las salidas reales van a
  `docs/evidencias/NNN-*.txt`.
- **`main`:** no hacer push directo. Todo entra por PR, con la aprobación del otro y el CI en verde.
- **Revisiones de la IA:** si el agente comprueba algo por ti, dilo en la PR («comprobado con
  Claude Code; veredictos confirmados por `abcb5-ua`»), como hicimos en §2.3.

## Cuándo avisar a `aggg15`

- Antes de tocar piezas comunes: migraciones fuera de tu rango, el contrato OpenAPI común,
  `compose.yaml` o la constitución.
- Si una decisión de 002/004 afecta a 001/003. Por ejemplo, el redondeo (P04) o cómo el carrito
  guarda el precio (RULE-020).
- Si encuentras en el legacy algo que contradice `BUSINESS_RULES.md` o `docs/memoria.md` §2.3.
