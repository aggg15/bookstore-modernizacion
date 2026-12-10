# Trabajo en equipo

Integrantes: `aggg15` y `abcb5-ua`. Reparto en [agrupamiento](docs/agrupamiento.md).

## Preparar una copia propia

Requisitos: Git, Docker y Docker Compose, Python 3.8+ (`python3`), Claude Code, Spec Kit 1.0.11
(`uv tool install 'specify-cli==1.0.11'`). Para el backend y el frontend, JDK 25 y Node.js 24 LTS.
Opcional y recomendable para `assess`: `scc` o `cloc` (`brew install scc`).

```sh
git clone <URL del repositorio>
cd <repositorio>
# Copiar el legacy de Moodle (no está en Git) y verificar que es idéntico al del compañero:
bash tools/preparar-legacy.sh /ruta/a/BookStoreNuevoOpencode
```

Si la verificación falla, borrar `legacy/BookStore` y volver a copiarlo desde el original de Moodle.
No se corrige a mano.

## Claude Code y el plugin

Abrir Claude Code en la raíz del repositorio. `.claude/settings.json` declara el plugin
`code-modernization@claude-plugins-official` y la regla que impide editar `legacy/`. Si Claude Code
no ofrece instalar el plugin al confiar en la carpeta:

```text
/plugin marketplace add anthropics/claude-plugins-official
/plugin install code-modernization@claude-plugins-official
```

Spec Kit ya está inicializado (`.specify/`, skills en `.claude/skills/`): **no** hay que volver a
ejecutar `specify init`. Las skills se invocan como `/speckit-specify`, `/speckit-clarify`, etc.
Las preferencias personales van en `.claude/settings.local.json`, que no se sube.

## Fase 1: análisis

Cada comando se ejecuta una sola vez y su salida se revisa antes del siguiente (ver reparto):

```text
/code-modernization:modernize-assess BookStore
/code-modernization:modernize-map BookStore
/code-modernization:modernize-extract-rules BookStore "<patrón de Catálogo y Carrito>"
```

Se integra en `main` mediante PR (rama `000-analisis`), se revisan las reglas P0 y se etiqueta
`v0-analisis`.

## Flujo por especificación

1. Actualizar `main` (`git switch main && git pull --ff-only`) y revisar `git status`.
2. Ejecutar `/speckit-specify` en Claude Code: crea la rama y la carpeta `specs/NNN-nombre/`.
   Publicar la rama y abrir su issue.
3. `/speckit-clarify` → commit → etiqueta `NNN-clarify`.
4. `/speckit-plan`, `/speckit-tasks`, `/speckit-analyze` (informe en `specs/NNN-…/analysis/`).
5. `/speckit-implement` en commits pequeños que citan la tarea: `feat(001): listar libros destacados (T012)`.
6. Abrir la PR hacia `main` con la plantilla. El compañero revisa el diff, comprueba al menos un
   escenario y deja comentarios por escrito. Integrar solo con su aprobación y el CI en verde, y en ese caso
   el mismo día (D09). Integrar con «Create a merge commit»: así cada commit conserva su autor. El
   squash está desactivado en el repositorio, porque juntaría los commits de los dos a nombre de quien
   abrió la PR.
7. Etiquetar `NNN-implementada` sobre el merge.

Los commits y las PR no llevan `Co-Authored-By: Claude` ni «Generated with Claude Code»: Claude Code
no es integrante y no debe aparecer como contributor (`.claude/settings.json` desactiva esas líneas;
si aun así aparecen, quitarlas antes de hacer push).

No usar force push ni sobrescribir commits ajenos. Si Git rechaza un push, recuperar y conciliar.
Los cambios en piezas comunes (migraciones Flyway, OpenAPI, `compose.yaml`, constitución) se avisan
en la PR.

## Comprobaciones automáticas

`.github/workflows/ci.yml` comprueba que no se versionan el legacy ni los secretos y la coherencia
de las especificaciones con `plan.md`. También compila y prueba el backend (Maven o Gradle, con
Testcontainers) y el frontend (`npm ci`, lint, pruebas y build) en cuanto existan. Se ejecuta en
`main`, en las ramas `NNN-*` y en las PR.

## Entrega

Dos zip de 100 MB como máximo entre los dos: `Proyecto2SDD_G27.zip` y `Demo2SDD_G27.zip` (grupo G27). Sin
`node_modules`, `target`, `build`, `.next`, `legacy/` ni `SECRETS.local.md`. Los genera y comprueba
`bash tools/empaquetar-entrega.sh G27`.
