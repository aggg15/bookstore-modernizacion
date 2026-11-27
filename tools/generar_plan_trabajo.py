"""Genera docs/plan-de-trabajo.pdf (fases, reparto, validaciones y comprobaciones).

Uso, desde la raíz del repositorio:
    uv run --with reportlab python3 tools/generar_plan_trabajo.py
"""

from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import cm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    KeepTogether,
    PageBreak,
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)

RAIZ = Path(__file__).resolve().parent.parent
SALIDA = RAIZ / "docs" / "plan-de-trabajo.pdf"
VERSION = "v1 · 27/11/2026"

# --- Tipografía -----------------------------------------------------------------------------
FUENTES = Path("/System/Library/Fonts/Supplemental")
try:
    pdfmetrics.registerFont(TTFont("Txt", str(FUENTES / "Arial.ttf")))
    pdfmetrics.registerFont(TTFont("Txt-B", str(FUENTES / "Arial Bold.ttf")))
    pdfmetrics.registerFont(TTFont("Txt-I", str(FUENTES / "Arial Italic.ttf")))
    pdfmetrics.registerFont(TTFont("Txt-BI", str(FUENTES / "Arial Bold Italic.ttf")))
    pdfmetrics.registerFont(TTFont("Sim", str(FUENTES / "Arial Unicode.ttf")))
    pdfmetrics.registerFontFamily("Txt", normal="Txt", bold="Txt-B", italic="Txt-I", boldItalic="Txt-BI")
    BASE, NEGRITA, SIMBOLOS = "Txt", "Txt-B", "Sim"
except Exception:  # fuera de macOS: fuentes estándar (sin casillas Unicode)
    BASE, NEGRITA, SIMBOLOS = "Helvetica", "Helvetica-Bold", "ZapfDingbats"

CASILLA = "☐" if SIMBOLOS == "Sim" else "o"

AZUL = colors.HexColor("#1F3A5F")
AZUL_CLARO = colors.HexColor("#E8EEF5")
AMBAR = colors.HexColor("#FFF4E0")
AMBAR_BORDE = colors.HexColor("#C98A1B")
GRIS = colors.HexColor("#5A5A5A")
LINEA = colors.HexColor("#C9D3DE")

st = {
    "titulo": ParagraphStyle("titulo", fontName=NEGRITA, fontSize=26, leading=31, textColor=AZUL),
    "subtitulo": ParagraphStyle("subtitulo", fontName=BASE, fontSize=13, leading=18, textColor=GRIS),
    "h1": ParagraphStyle("h1", fontName=NEGRITA, fontSize=16, leading=20, textColor=AZUL,
                         spaceBefore=6, spaceAfter=8),
    "h2": ParagraphStyle("h2", fontName=NEGRITA, fontSize=12, leading=15, textColor=AZUL,
                         spaceBefore=10, spaceAfter=4),
    "p": ParagraphStyle("p", fontName=BASE, fontSize=9.5, leading=13, spaceAfter=5, alignment=TA_LEFT),
    "nota": ParagraphStyle("nota", fontName=BASE, fontSize=8.5, leading=11.5, textColor=GRIS, spaceAfter=4),
    "celda": ParagraphStyle("celda", fontName=BASE, fontSize=8.5, leading=11),
    "celda_b": ParagraphStyle("celda_b", fontName=NEGRITA, fontSize=8.5, leading=11, textColor=colors.white),
    "item": ParagraphStyle("item", fontName=BASE, fontSize=9.2, leading=12.5, leftIndent=14,
                           firstLineIndent=-14, spaceAfter=2.5),
}

ANCHO = A4[0] - 4 * cm


def P(texto, estilo="p"):
    return Paragraph(texto, st[estilo])


def c(texto):
    """Fragmento de código en línea."""
    return f'<font name="Courier" size="8.3">{texto}</font>'


def casilla(texto, quien=None):
    marca = f'<font name="{SIMBOLOS}" size="10">{CASILLA}</font>'
    sufijo = f' <font color="#5A5A5A">· {quien}</font>' if quien else ""
    return Paragraph(f"{marca}&nbsp;&nbsp;{texto}{sufijo}", st["item"])


def vineta(texto):
    return Paragraph(f"•&nbsp;&nbsp;{texto}", st["item"])


def paso(n, texto, quien):
    return Paragraph(f"<b>{n}.</b>&nbsp;&nbsp;<b>[{quien}]</b> {texto}", st["item"])


def tabla(filas, anchos, cabecera=True, zebra=True):
    datos = []
    for i, fila in enumerate(filas):
        estilo = "celda_b" if (cabecera and i == 0) else "celda"
        datos.append([x if not isinstance(x, str) else Paragraph(x, st[estilo]) for x in fila])
    t = Table(datos, colWidths=[ANCHO * a for a in anchos], repeatRows=1 if cabecera else 0)
    estilos = [
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("GRID", (0, 0), (-1, -1), 0.4, LINEA),
        ("TOPPADDING", (0, 0), (-1, -1), 3.5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 3.5),
        ("LEFTPADDING", (0, 0), (-1, -1), 4.5),
        ("RIGHTPADDING", (0, 0), (-1, -1), 4.5),
    ]
    if cabecera:
        estilos.append(("BACKGROUND", (0, 0), (-1, 0), AZUL))
    if zebra:
        for i in range(1 if cabecera else 0, len(filas)):
            if i % 2 == 0:
                estilos.append(("BACKGROUND", (0, i), (-1, i), colors.HexColor("#F5F7FA")))
    t.setStyle(TableStyle(estilos))
    return t


def caja(titulo, contenido, fondo=AZUL_CLARO, borde=AZUL):
    filas = [[Paragraph(f"<b>{titulo}</b>", ParagraphStyle("cj", parent=st["p"], textColor=borde,
                                                           spaceAfter=0))]]
    filas += [[x] for x in contenido]
    t = Table(filas, colWidths=[ANCHO])
    t.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, -1), fondo),
        ("LINEBEFORE", (0, 0), (0, -1), 3, borde),
        ("LEFTPADDING", (0, 0), (-1, -1), 9),
        ("RIGHTPADDING", (0, 0), (-1, -1), 8),
        ("TOPPADDING", (0, 0), (-1, -1), 2),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 2),
        ("TOPPADDING", (0, 0), (-1, 0), 6),
        ("BOTTOMPADDING", (0, -1), (-1, -1), 6),
    ]))
    return KeepTogether([t, Spacer(1, 8)])


def puerta(nombre, items):
    return caja(f"Puerta {nombre}: no se pasa a la fase siguiente hasta que…",
                [casilla(t, q) for t, q in items], fondo=AMBAR, borde=AMBAR_BORDE)


def fase(codigo, titulo, meta, pasos, cierre, memoria=None):
    bloque = [P(f"{codigo} · {titulo}", "h2"),
              tabla([[f"<b>{k}</b>", v] for k, v in meta], [0.2, 0.8], cabecera=False, zebra=False)]
    bloque.append(Spacer(1, 5))
    out = [KeepTogether(bloque)]
    out += [paso(i, t, q) for i, (q, t) in enumerate(pasos, 1)]
    if memoria:
        out.append(P(f"<b>Memoria:</b> {memoria}", "nota"))
    out.append(Spacer(1, 4))
    out.append(puerta(codigo, cierre))
    return out


def pie(canvas, doc):
    canvas.saveState()
    canvas.setFont(BASE, 7.5)
    canvas.setFillColor(GRIS)
    canvas.drawString(2 * cm, 1.2 * cm, f"Plan de trabajo · Práctica SDD II · BookStore · {VERSION}")
    canvas.drawRightString(A4[0] - 2 * cm, 1.2 * cm, f"Página {doc.page}")
    canvas.setStrokeColor(LINEA)
    canvas.line(2 * cm, 1.5 * cm, A4[0] - 2 * cm, 1.5 * cm)
    canvas.restoreState()


A, B, AMBOS = "aggg15", "abcb5-ua", "ambos"

# --- Contenido ------------------------------------------------------------------------------
h = []

# Portada
h += [Spacer(1, 3 * cm), P("Plan de trabajo", "titulo"), Spacer(1, 4),
      P("Práctica SDD · Parte II · Modernización de BookStore<br/>"
        "De WebRatio a Spring Boot 4 + Next.js con code-modernization y GitHub Spec Kit", "subtitulo"),
      Spacer(1, 1.2 * cm)]
h.append(tabla([
    ["<b>Grupo</b>", "GXX <i>(pendiente)</i>"],
    ["<b>Integrantes</b>", f"{c('aggg15')} (propietario del repositorio) · {c('abcb5-ua')}. "
                           "Nombres académicos <i>pendientes</i>."],
    ["<b>Módulos</b>", "Catálogo (obligatorio) y Carrito (segundo módulo, decisión D02)"],
    ["<b>Versión</b>", VERSION],
    ["<b>Estado</b>", "<b>Propuesta.</b> No vale como acuerdo hasta que la aprobéis los dos (puerta F0)."],
], [0.2, 0.8], cabecera=False, zebra=False))
h.append(Spacer(1, 0.9 * cm))
h.append(caja("Cómo usar este documento", [
    vineta("La práctica se divide en ocho fases (F0–F7). Cada una termina en una <b>puerta</b>: una lista "
           "de casillas que hay que marcar antes de empezar la siguiente. Al lado de cada casilla pone quién "
           "la comprueba."),
    vineta("El apartado 5 recoge las <b>decisiones que tenéis que validar vosotros</b>; el 7, lo que tienes "
           "que verificar tú personalmente, porque no puedo darlo por hecho."),
    vineta("Imprimidlo o tenedlo abierto en cada reunión. Si algo cambia, se edita "
           f"{c('tools/generar_plan_trabajo.py')} y se vuelve a generar el PDF."),
    vineta("Fuente de verdad: el enunciado (docs/Practica-SDD-II-Modernizacion-BookStore.pdf). Si este plan "
           "contradice al enunciado, manda el enunciado."),
]))
h.append(caja("Estado a 27/11/2026", [
    vineta("<b>Hecho:</b> estructura del repositorio, Spec Kit 1.0.11 para Claude Code, protección del legacy, "
           "CI preparado, plantilla de PR, documentación base. Copia del legacy de "
           f"{c('aggg15')} verificada (1536 ficheros). Commit {c('906f7d1')} en {c('main')}, solo en local."),
    vineta("<b>Siguiente:</b> fase F0 (remoto en GitHub, protección de main, acuerdo de este plan)."),
]))
h.append(PageBreak())

# 1. Lecciones de la Parte I
h.append(P("1. Lo que quedó pendiente en la Parte I y cómo lo evitamos", "h1"))
h.append(P("Sale de docs/agrupamiento.md, docs/decisiones.md y README.md del repositorio de la Parte I. "
           "Cada fila se convierte en una casilla obligatoria de alguna puerta de este plan."))
h.append(tabla([
    ["Qué pasó en la Parte I", "Regla en esta práctica", "Dónde se controla"],
    ["Los nombres académicos siguieron «pendientes» hasta el final.",
     "Se completan antes de empezar el análisis.", "Puerta F0"],
    ["La ratificación de la Constitution quedó pendiente.",
     "La constitución entra en main solo con la aprobación de abcb5-ua en su PR; esa aprobación es la "
     "ratificación.", "Puerta F2"],
    ["La PR #10 (HU-06) se integró sin aprobación ni comentarios, y la protección de main se bajó a "
     "0 aprobaciones.",
     "main exige 1 aprobación, también para administradores. <b>Integra el revisor, nunca el autor.</b> "
     "La protección no se toca sin acordarlo por escrito.", "Puertas F0 y F5"],
    ["El reparto de HU-07 y HU-08 se decidió sobre la marcha (19/11).",
     "El reparto completo (specs, fase 1, memoria y demo) se acuerda en F0 y queda fechado en "
     "agrupamiento.md.", "Puerta F0"],
    ["HU-08 quedó en revisión al final, y la memoria y la demo sin terminar.",
     "La memoria se escribe fase a fase, no al final. Se fija una fecha interna de cierre de la "
     "última PR con margen antes de la entrega.", "Puertas F1–F7 y apartado 6"],
], [0.38, 0.44, 0.18]))
h.append(Spacer(1, 10))

# 2. Visión general
h.append(P("2. Visión general de las fases", "h1"))
h.append(tabla([
    ["Fase", "Qué se hace", "Responsable", "Resultado / etiqueta"],
    ["F0", "Preparación del equipo: GitHub, protección, legacy, plugin, acuerdo del plan", AMBOS,
     "Repositorio remoto protegido; plan acordado"],
    ["F1", "Análisis del legacy: assess, map, extract-rules y revisión humana de reglas P0",
     f"assess {A} · map {B} · extract-rules juntos", f"analysis/BookStore/ · {c('v0-analisis')}"],
    ["F2", "Constitución del proyecto", f"redacta {A} · revisa {B}", ".specify/memory/constitution.md"],
    ["F3", "Especificar y aclarar 001–004", "cada responsable", f"spec.md · {c('NNN-clarify')}"],
    ["F4", "Plan, tareas y analyze por especificación", "cada responsable",
     "plan.md, contracts/, tasks.md, analysis/"],
    ["F5", "Implementación, revisión cruzada e integración", "cada responsable + revisor",
     f"código y pruebas · {c('NNN-implementada')}"],
    ["F6", "Despliegue y verificación integrada", f"compose {A} · máquina limpia {B}",
     "docker compose up en máquina limpia; Playwright; comparación con el legacy"],
    ["F7", "Memoria, demo y entrega", AMBOS, "Proyecto2SDD_GXX.zip · Demo2SDD_GXX.zip · URL"],
], [0.07, 0.43, 0.24, 0.26]))
h.append(Spacer(1, 6))
h.append(P("<b>Dependencias.</b> F1 → F2 → F3. 001 y 002 se especifican en paralelo. 001 implementa primero "
           "el esqueleto común (backend, frontend, compose, CI real, migración del catálogo), del que "
           "dependen 002, 003 y 004. 003 va antes que 004, porque la persistencia se apoya en las "
           "operaciones del carrito. F6 empieza en cuanto 001 está integrada y se cierra con las cuatro."))
h.append(PageBreak())

# 3. Fases en detalle
h.append(P("3. Fases en detalle", "h1"))

h += fase("F0", "Preparación del equipo", [
    ("Objetivo", "Que los dos podáis trabajar igual, con la protección activa y el plan acordado."),
    ("Responsables", f"{A} (repositorio) y {B} (su copia)"),
    ("Salida", "Repositorio privado en GitHub, main protegida, legacy verificado en las dos copias, "
               "agrupamiento.md acordado y fechado."),
], [
    (A, f"Crear el repositorio privado y subir {c('main')} y su historial. Si me lo pides, lo hago yo con "
        f"{c('gh')}."),
    (A, f"Invitar a {c('abcb5-ua')} con permiso de escritura. {B} acepta la invitación."),
    (A, "Proteger main: PR obligatoria, 1 aprobación, comprobación «estructura» del CI obligatoria, "
        "sin force push ni borrado, y la regla aplicada también a administradores."),
    (B, f"Clonar y ejecutar {c('bash tools/preparar-legacy.sh /ruta/a/BookStoreNuevoOpencode')}. Debe "
        "terminar en OK con 1536 ficheros."),
    (AMBOS, f"Abrir Claude Code en la raíz. Comprobar en {c('/plugin')} que code-modernization está "
            f"instalado y que {c('/speckit-specify')} aparece entre las skills."),
    (AMBOS, "Arrancar el legacy desde una copia aparte (no desde legacy/) en http://localhost:8088 y entrar "
            "con user/user y con admin/admin."),
    (AMBOS, "Leer este plan y cerrar las decisiones del apartado 5 marcadas «F0»: reparto, fechas, nombres "
            "y rangos de Flyway."),
    (B, "Registrar el acuerdo en docs/agrupamiento.md con la fecha y abrir la PR. La aprueba e integra "
        f"{A}. Es la primera PR del proyecto y sirve para probar la protección."),
], [
    ("El CI se ha ejecutado en GitHub y está en verde.", A),
    ("Un push directo a main es rechazado (probadlo con un commit vacío).", A),
    (f"{B} ha pegado en la PR de F0 la salida OK de preparar-legacy.sh.", B),
    ("agrupamiento.md dice «Acordado el &lt;fecha&gt;», no «propuesta», y lo han aprobado los dos.", AMBOS),
    ("Nombres académicos y número de grupo completos en agrupamiento.md y en la portada de la memoria.", AMBOS),
    ("El calendario del apartado 6 tiene fechas objetivo.", AMBOS),
], memoria="Portada, Repositorio y el inicio de §7 Planificación.")

h += fase("F1", "Análisis del legacy con code-modernization", [
    ("Objetivo", "Inventario, mapa y reglas de negocio de Catálogo y Carrito, revisadas por personas."),
    ("Rama", f"{c('000-analisis')}, integrada por PR"),
    ("Regla", "Cada comando se ejecuta una sola vez. Si se corta, se reanuda, no se relanza desde cero. "
              "Revisad la salida antes de pasar al siguiente."),
], [
    (A, f"{c('/code-modernization:modernize-assess BookStore')}. En ASSESSMENT.md revisar dos cosas. "
        "Contrastar sus dominios con los seis módulos destino. Comprobar si el patrón que recomienda "
        "coincide con la reconstrucción. Apartar los hallazgos de seguridad que afecten a Catálogo y "
        f"Carrito, porque van a la constitución. Comprobar que {c('git status')} no muestra "
        "SECRETS.local.md."),
    (B, f"{c('/code-modernization:modernize-map BookStore')}. Con TOPOLOGY.html, listar los JSP, "
        "descriptores .descr, entidades y tablas de Catálogo y de Carrito, y proponer el patrón para "
        "extract-rules."),
    (AMBOS, f"{c('/code-modernization:modernize-extract-rules BookStore &quot;&lt;patrón&gt;&quot;')}, una vez "
            "y juntos. Si pregunta, elegir un subconjunto."),
    (AMBOS, "Revisar las reglas P0 de vuestras specs (reparto en el apartado 4). Para cada una: ¿existe la "
            "cita fichero:línea?, ¿dice lo que afirma la tarjeta?, ¿se reproduce en localhost:8088? "
            "Clasificarla como confirmada, corregida o descartada, con su evidencia. Contrastarla con O01–O11."),
    (AMBOS, "Anotar cualquier texto del legacy con forma de instrucción (no se sigue) y cualquier "
            "credencial encontrada, sin copiarla."),
    (AMBOS, "Rellenar docs/trazabilidad.md con una fila por regla de los dos módulos: regla, prioridad, "
            "especificación destino y estado preliminar."),
    (AMBOS, "Abrir la PR de 000-analisis. Cada uno comprueba por su cuenta al menos 3 reglas P0 del otro y "
            f"lo deja comentado. Integrar y etiquetar {c('v0-analisis')}."),
], [
    ("analysis/BookStore/ tiene ASSESSMENT.md, BUSINESS_RULES.md, DATA_OBJECTS.md, ARCHITECTURE.mmd, "
     "call-graph.mmd, data-lineage.mmd, critical-path.mmd, topology.json, TOPOLOGY.html y REPORT.html.", A),
    ("SECRETS.local.md no está en Git (el CI lo comprueba, pero miradlo).", A),
    ("Todas las P0 de Catálogo y Carrito están clasificadas y tienen su evidencia.", AMBOS),
    ("Cada uno ha comprobado reglas del otro, y consta en comentarios de la PR.", AMBOS),
    (f"La etiqueta {c('v0-analisis')} está en GitHub sobre el merge.", A),
], memoria="§2 Análisis del legacy completo. §2.1 la escribe aggg15, §2.2 abcb5-ua y §2.3 cada uno sus reglas.")

h += fase("F2", "Constitución", [
    ("Responsables", f"redacta {A} con {c('/speckit-constitution')} · revisa y ratifica {B}"),
    ("Entradas", "ASSESSMENT.md (deuda y seguridad), arquitectura-destino.md y decisiones.md"),
], [
    (A, "Redactar la constitución con principios verificables: cada uno dice cómo se comprueba."),
    (A, "Incluir los principios mínimos de §6.1 del enunciado, que se repasan en la puerta."),
    (A, "Incluir también: el legacy no se toca, trazabilidad RULE → FR → prueba, y los rangos de Flyway "
        "acordados (V7)."),
    (B, "Revisar con la puerta en la mano y aprobar la PR. Esa aprobación es la ratificación."),
], [
    ("Pila y versiones fijadas de la arquitectura destino; monolito modular con límites explícitos.", B),
    ("Toda regla P0 de los módulos modernizados tiene ≥ 1 prueba automática que la nombra y se ejecuta.", B),
    ("BigDecimal/numeric; cálculo y validación en el servidor; precio histórico en líneas de pedido.", B),
    ("Seguridad: autorización en backend, hash adaptativo, CSRF, cookies seguras y respuesta a los "
     "hallazgos de ASSESSMENT.md que nos afectan.", B),
    ("Calidad: JUnit, Testcontainers con PostgreSQL, ≥ 1 Playwright por módulo, Flyway versionado, "
     "accesibilidad y diseño adaptable.", B),
    ("PR aprobada por abcb5-ua con comentarios e integrada en main.", AMBOS),
], memoria="§3 Diseño (principios y por qué).")

h += fase("F3", "Especificar y aclarar (001–004)", [
    ("Responsables", f"001 y 003: {A} · 002 y 004: {B} (revisa siempre el otro)"),
    ("Entradas", "BUSINESS_RULES.md del módulo, flujos de topology.json, decisiones.md"),
    ("Orden", "001 y 002 en paralelo; 003 cuando 001 esté en plan; 004 después del clarify de 003."),
], [
    ("resp.", "Crear la issue «NNN · título» en GitHub, asignada al responsable."),
    ("resp.", f"{c('/speckit-specify')} pidiendo el número explícito (p. ej. «número 002»). Spec Kit "
              "numera según las carpetas specs/ de tu copia: si las dos personas crean a la vez, ambas "
              "obtendrían el mismo número. Publicar la rama en cuanto exista."),
    ("resp.", "Revisar spec.md. Cada FR cita su RULE-xxx. Los escenarios salen de las tarjetas, en "
              "formato Dado/Cuando/Entonces. Los cambios intencionados van marcados y justificados. "
              "No contiene detalles de implementación."),
    ("resp.", f"{c('/speckit-clarify')} con las reglas que «requieren confirmación» y las decisiones P0x "
              f"que le tocan (apartado 5). Commit, y etiqueta {c('NNN-clarify')}."),
    ("resp.", "Abrir la PR <b>en borrador</b> para que el revisor comente la spec antes del plan."),
    ("resp.", "Pasar las decisiones cerradas a docs/decisiones.md (P0x → Dxx)."),
], [
    ("No hay FR sin RULE, ni ninguna RULE P0 del alcance de la spec sin FR o sin justificación.", "revisor"),
    ("Los cambios intencionados están marcados y justificados (búsqueda de cliente, visitantes, "
     "persistencia…).", "revisor"),
    ("La sección Clarifications está rellena y las P0x de la spec están cerradas.", "revisor"),
    ("El revisor ha comentado la spec en la PR en borrador.", "revisor"),
    (f"La etiqueta {c('NNN-clarify')} está publicada.", "resp."),
], memoria="§3 Diseño (cambios intencionados) y §4 Implementación (recorrido Spec Kit).")

h += fase("F4", "Plan, tareas y analyze", [
    ("Responsables", "cada responsable con su spec"),
    ("Entradas", "arquitectura-destino.md, DATA_OBJECTS.md, data-lineage.mmd, structure.sql y data.sql"),
], [
    ("resp.", f"{c('/speckit-plan')}: paquetes del módulo, entidades, migración Flyway (en su rango), "
              "contrato OpenAPI en contracts/ y componentes Next.js. 001 fija la pila y las versiones "
              "(P01, P07) y el compose (P06); el resto las reutiliza."),
    ("resp.", f"{c('/speckit-tasks')}: las pruebas de cada regla P0 van <b>antes</b> de la tarea que las "
              "satisface, y cada tarea de prueba nombra su RULE."),
    ("resp.", f"{c('/speckit-analyze')}: guardar el informe en {c('specs/NNN-…/analysis/')}, resolver los "
              "CRITICAL y, si hay cambios, repetir y guardar el segundo informe."),
    ("revisor", "Revisar plan.md, contracts/ y tasks.md en la PR en borrador. Avisar si toca piezas comunes "
                "(Flyway, OpenAPI, compose, constitución)."),
], [
    ("El informe de analyze está guardado y no tiene hallazgos CRITICAL abiertos.", "resp."),
    ("Cada regla P0 de la spec tiene una tarea de prueba anterior a su implementación.", "revisor"),
    ("Las migraciones usan el rango acordado de la spec.", "revisor"),
])

h += fase("F5", "Implementación, revisión e integración", [
    ("Responsables", "cada responsable implementa; el revisor revisa e <b>integra</b>"),
], [
    ("resp.", f"{c('/speckit-implement')} en commits pequeños: {c('feat(003): calcular el total (T014)')}. "
              "Marcar las tareas hechas en tasks.md."),
    ("resp.", "Ejecutar las pruebas de verdad y guardar la salida en docs/evidencias/NNN-*.txt. No "
              "registrar como ejecutada una prueba que no se ha ejecutado."),
    ("resp.", "Actualizar docs/trazabilidad.md con el nombre real de cada prueba y su estado."),
    ("resp.", f"Opcional: {c('/speckit-converge')}, con el informe en analysis/."),
    ("resp.", "Pasar la PR a «lista» con la plantilla rellena y el CI en verde."),
    ("revisor", "Leer el diff y probar al menos un escenario en la aplicación. Dejar comentarios por "
                "escrito, aprobar e integrar."),
    ("revisor", f"Etiquetar {c('NNN-implementada')} sobre el merge y actualizar la tabla de autoría de "
                "agrupamiento.md."),
], [
    ("CI en verde, con las pruebas P0 de la spec ejecutándose en él.", "revisor"),
    ("La aprobación y los comentarios del revisor constan en GitHub (no basta un «LGTM» vacío).", "revisor"),
    ("La PR la ha integrado el revisor, no el autor.", "revisor"),
    ("tasks.md tiene marcadas las tareas hechas, y las que no lo están se explican en la PR.", "resp."),
    (f"La etiqueta {c('NNN-implementada')} está publicada.", "revisor"),
], memoria="§4 Implementación, citando commits por su identificador, y §5 Pruebas de la spec.")

h += fase("F6", "Despliegue y verificación integrada", [
    ("Responsables", f"{A} monta compose (dentro de 001) · {B} lo verifica en máquina limpia y "
                     "compara con el legacy"),
], [
    (A, "compose.yaml con proxy inverso, frontend, backend y PostgreSQL 18 con volumen, comprobaciones de "
        "salud y configuración por variables de entorno. Solo .env.example en Git."),
    (A, "Flyway crea el esquema y carga los datos del legacy: comprobar los recuentos de 60 libros, "
        "14 categorías y 69 autores."),
    (B, f"Máquina limpia: clon nuevo en otra carpeta u otro ordenador, {c('cp .env.example .env')}, "
        f"{c('docker compose up -d --build')}. Tiene que funcionar sin pasos manuales."),
    (AMBOS, "Playwright: al menos un recorrido de Catálogo y otro de Carrito, ejecutándose en CI."),
    (B, "Comparar con el legacy los mismos 3 libros: precio y ahorro iguales, o el cambio documentado. "
        "Comparar también el mismo flujo de carrito. Las capturas van a docs/evidencias/."),
    (AMBOS, "Recorrido cruzado entre las cuatro specs: buscar (001) → ficha (002) → añadir y modificar (003) → "
            "cerrar el navegador y recuperar el carrito; iniciar sesión y combinarlo (004)."),
    (A, "README.md: arranque, usuarios de prueba y cómo ejecutar las pruebas."),
], [
    ("El arranque en máquina limpia funciona, lo ha comprobado abcb5-ua y la salida está en "
     "docs/evidencias/.", B),
    ("Los recuentos de datos migrados coinciden con el legacy.", A),
    ("Los Playwright de los dos módulos pasan en CI.", AMBOS),
    ("Las diferencias con el legacy están todas explicadas como cambio intencionado o corrección.", AMBOS),
], memoria="§5 Pruebas (comparación con el legacy) y §6 Despliegue.")

h += fase("F7", "Memoria, demo y entrega", [
    ("Responsables", "ambos (reparto de apartados en el apartado 4)"),
], [
    (AMBOS, "Repasar la memoria completa con los commits citados, el resumen de cobertura P0 y el esfuerzo "
            "real de cada uno."),
    (AMBOS, "Demo en el estilo de la Parte I: vídeos .mp4 y página HTML de apoyo con los escenarios de las "
            "cuatro specs. Cada uno graba los suyos y abcb5-ua monta la página."),
    (A, "Generar Proyecto2SDD_GXX.zip (con .git) y Demo2SDD_GXX.zip sin node_modules, target, build, .next, "
        "legacy/ ni SECRETS.local.md. Entre los dos, ≤ 100 MB."),
    (B, "Descomprimir los zip en una carpeta limpia y comprobar que están todos los entregables y que "
        "arranca."),
    (AMBOS, "Entregar en Moodle los dos zip y la URL del repositorio."),
], [
    ("Toda la checklist del apartado 8 está marcada.", AMBOS),
], memoria="§7 Planificación (cronología real), §8 Conclusiones y Anexos.")
h.append(PageBreak())

# 4. Reparto
h.append(P("4. Reparto de tareas", "h1"))
h.append(P("Propuesta equilibrada: 001 lleva el esqueleto común, así que aggg15 asume además compose y "
           "CI, y abcb5-ua la verificación en máquina limpia, la comparación con el legacy y la página "
           "de la demo. <b>Hay que validarlo (V1 y V2).</b>"))
h.append(tabla([
    ["Fase", c("aggg15"), c("abcb5-ua")],
    ["F0", "Repositorio remoto, invitación y protección de main", "Clon, legacy verificado, PR del acuerdo"],
    ["F1", "assess y revisión de las P0 de 001 y 003", "map, propuesta de patrón y revisión de las P0 de 002 y 004"],
    ["F1 (juntos)", "extract-rules y revisión cruzada de 3+ reglas del otro", "extract-rules y revisión cruzada de 3+ reglas del otro"],
    ["F2", "Redacta la constitución", "Revisa y ratifica la constitución"],
    ["F3–F5 (autor)", "001-catalogo-navegacion (+ esqueleto común, CI real, compose, migración del "
                      "catálogo) y 003-carrito-articulos",
     "002-catalogo-ficha-libro y 004-carrito-persistente (+ pieza mínima de identidad)"],
    ["F3–F5 (revisor)", "Revisa e integra 002 y 004", "Revisa e integra 001 y 003"],
    ["F6", "compose, datos migrados, README", "Máquina limpia, comparación con el legacy, capturas"],
    ["F7", "Genera los zip", "Comprueba los zip y monta la página de la demo"],
], [0.17, 0.42, 0.41]))
h.append(Spacer(1, 8))
h.append(P("Reglas P0 por especificación (para la revisión de F1)", "h2"))
h.append(tabla([
    ["Spec", "Reglas que revisa su responsable"],
    ["001 · aggg15", "Inicio, destacados, categorías y jerarquía, listado por categoría, búsqueda"],
    ["002 · abcb5-ua", "Ficha, autores, precio de venta, ahorro, reseñas editoriales, comentarios"],
    ["003 · aggg15", "Añadir, modificar y quitar artículos; precio unitario; cantidades; importes parciales y total"],
    ["004 · abcb5-ua", "Sesión y propietario del carrito, visitantes, confirmación y vaciado; credenciales"],
], [0.2, 0.8]))
h.append(Spacer(1, 8))
h.append(P("Memoria y demo", "h2"))
h.append(tabla([
    ["Apartado", "Escribe", "Revisa"],
    ["Portada, Repositorio, §1 Introducción", A, B],
    ["§2.1 Síntesis del assessment", A, B],
    ["§2.2 Mapa y piezas de cada módulo", B, A],
    ["§2.3 Revisión de reglas", "cada uno las de sus specs", "el otro"],
    ["§3 Diseño, §4 Implementación, §5 Pruebas", "cada uno lo de sus specs; las partes comunes, a medias", "el otro"],
    ["§6 Despliegue", A, B],
    ["§7 Planificación (esfuerzo real)", "cada uno el suyo", "—"],
    ["§8 Conclusiones y Anexos (prompts)", AMBOS, AMBOS],
    ["Demo: vídeos", "cada uno los escenarios de sus specs", "el otro"],
    ["Demo: página HTML", B, A],
], [0.45, 0.35, 0.2]))
h.append(PageBreak())

# 5. Validaciones
h.append(P("5. Lo que necesito que validéis", "h1"))
h.append(P("Hasta que no las validéis, son propuestas mías. Las de F0 bloquean el arranque. Las de F3/F4 se "
           "cierran con /speckit-clarify o /speckit-plan y quedan registradas en la spec y en decisiones.md."))
h.append(P("Antes de empezar (F0)", "h2"))
h.append(tabla([
    ["#", "Decisión", "Mi propuesta", "Quién"],
    ["V1", "Reparto de especificaciones", "El del apartado 4 (001 y 003 aggg15; 002 y 004 abcb5-ua)", AMBOS],
    ["V2", "Reparto de fase 1, memoria y demo", "El del apartado 4", AMBOS],
    ["V3", "Nombres académicos y número de grupo", "— (no los invento)", AMBOS],
    ["V4", "Fecha de entrega y fechas internas", "El enunciado no da fecha; miradla en Moodle y "
                                                "rellenad el apartado 6", AMBOS],
    ["V5", "Remoto en GitHub", f"Privado, a nombre de aggg15 (nombre a elegir). Lo creo yo con {c('gh')} "
                               "si me lo confirmas", A],
    ["V6", "Protección de main", "PR obligatoria, 1 aprobación, CI «estructura» obligatorio, incluye a "
                                 "los administradores y prohíbe el force push", A],
    ["V7", "Versiones de Flyway por spec, para que no choquen", "001: V1–V9 · 002: V10–V19 · 003: V20–V29 · "
                                                                "004: V30–V39", AMBOS],
], [0.06, 0.28, 0.5, 0.16]))
h.append(P("Durante el análisis y las especificaciones", "h2"))
h.append(tabla([
    ["#", "Decisión", "Lo que dice el legacy y mi propuesta", "Dónde"],
    ["V8", "Patrón para extract-rules", "Lo propone abcb5-ua tras map; lo aprobáis antes de lanzarlo", "F1"],
    ["V9", "Búsqueda para clientes", "El legacy solo la tiene en administración (O05) y el enunciado la "
                                     "exige en Catálogo. Propuesta: cambio intencionado", "001 clarify"],
    ["V10", "Jerarquía padre/hija", "El inicio del legacy muestra una lista plana (O04) y el enunciado pide "
                                    "jerarquía. Comprobar en los datos cómo está modelada", "001 clarify"],
    ["V11", "Visitantes compran", "El legacy oculta «Buy» sin sesión (O06) y el enunciado pide carrito de "
                                  "visitantes. Propuesta: cambio intencionado", "003/004 clarify"],
    ["V12", "Añadir dos veces el mismo libro", "El legacy crea otra línea (O07). Conservarlo o sumar la "
                                               "cantidad, justificándolo", "003 clarify"],
    ["V13", "P01 Next.js o React con Vite", "Next.js: es la pila de destino y el catálogo es público", "001 plan"],
    ["V14", "P03 carrito de visitante", "Identificador en cookie; fijar la expiración y la combinación al "
                                       "iniciar sesión", "004 clarify"],
    ["V15", "P04 moneda y redondeo", "Comprobar la moneda en el legacy; numeric con escala 2 y redondeo "
                                     "explícito, decidido por escrito", "002/003 clarify"],
    ["V16", "P05 credenciales", "Están en claro (O11). Migrarlas a hash adaptativo sin conservar el "
                                "texto plano", "004 clarify"],
    ["V17", "P02 botón «Confirm» / pedidos", "Pedidos queda fuera de alcance; decidir qué hace el "
                                            "carrito al confirmar", "004 clarify"],
    ["V18", "P06 entorno y P07 versiones", "Fijar versiones exactas en el plan de 001; copias de "
                                           "seguridad: volumen y, como mucho, un procedimiento documentado",
     "001 plan"],
], [0.06, 0.24, 0.52, 0.18]))
h.append(PageBreak())

# 6. Calendario
h.append(P("6. Calendario", "h1"))
h.append(P("La fecha de entrega no aparece en el enunciado: consultadla en Moodle y rellenad las fechas "
           "objetivo en F0. Reservad los últimos días para F6–F7 y la revisión de la última PR, que fue "
           "lo que se quedó sin cerrar en la Parte I."))
h.append(tabla([
    ["Hito", "Responsable", "Fecha objetivo", "Fecha real"],
    ["F0 · plan acordado y repositorio protegido", AMBOS, "", ""],
    ["F1 · v0-analisis", AMBOS, "", ""],
    ["F2 · constitución ratificada", f"{A} / {B}", "", ""],
    ["001-clarify · 002-clarify", f"{A} · {B}", "", ""],
    ["003-clarify · 004-clarify", f"{A} · {B}", "", ""],
    ["001-implementada (esqueleto común)", A, "", ""],
    ["002-implementada", B, "", ""],
    ["003-implementada", A, "", ""],
    ["004-implementada", B, "", ""],
    ["F6 · máquina limpia y comparación", f"{B} / {A}", "", ""],
    ["Última PR integrada (margen ≥ 3 días antes de entregar)", AMBOS, "", ""],
    ["F7 · memoria y demo cerradas", AMBOS, "", ""],
    ["Entrega en Moodle", AMBOS, "", ""],
], [0.46, 0.22, 0.16, 0.16]))
h.append(Spacer(1, 12))

# 7. Lo que tienes que verificar tú
h.append(P("7. Lo que tienes que verificar tú (aggg15)", "h1"))
h.append(P("Ahora", "h2"))
h += [casilla(t) for t in [
    "Pasar este PDF a abcb5-ua y acordar V1–V7. Hasta entonces, el reparto sigue siendo una propuesta.",
    "Decirme si creo el remoto (V5) y con qué nombre, o crearlo tú.",
    "Reiniciar Claude Code en esta carpeta y comprobar en /plugin que code-modernization está instalado.",
    f"Opcional: {c('brew install scc')}, para que assess tenga métricas precisas.",
    "Mirar en Moodle la fecha de entrega y rellenar el apartado 6.",
]]
h.append(P("En cada puerta", "h2"))
h += [casilla(t) for t in [
    "Que las casillas las ha marcado quien dice, y no solo yo. Puedo comprobar ficheros, etiquetas y CI, "
    "pero no acuerdos ni revisiones humanas.",
    "Que ninguna PR se integra sin la aprobación del otro ni sin comentarios escritos (lección de la PR #10).",
    "Que la sección de la memoria de esa fase está escrita antes de pasar a la siguiente.",
    "Que las etiquetas están publicadas en GitHub y no solo en tu copia local.",
]]
h.append(P("Cosas que yo no puedo dar por hechas", "h2"))
h += [vineta(t) for t in [
    "El acuerdo de abcb5-ua sobre el reparto, sus revisiones y sus nombres: no los invento.",
    "La verificación humana de las reglas P0. Puedo leer el código y ayudar a reproducirlas en la "
    "aplicación, pero la revisión se evalúa como vuestra y la tenéis que hacer vosotros.",
    "Que la demo se graba y que los zip se suben a Moodle.",
    "Que la copia del legacy de abcb5-ua está verificada: necesito ver su salida OK.",
]]
h.append(PageBreak())

# 8. Checklist de entrega
h.append(P("8. Checklist final de entrega", "h1"))
h.append(P("Proyecto2SDD_GXX.zip (enunciado §8.1)", "h2"))
h += [casilla(t, q) for t, q in [
    ("analysis/BookStore/: ASSESSMENT.md, BUSINESS_RULES.md, DATA_OBJECTS.md, ARCHITECTURE.mmd, "
     "call-graph.mmd, data-lineage.mmd, critical-path.mmd, topology.json, TOPOLOGY.html, REPORT.html", A),
    ("backend/, frontend/, compose.yaml, Dockerfiles, .env.example, migraciones Flyway, pruebas, README.md", A),
    (f"Funciona con {c('docker compose up -d --build')} tras descomprimir en una carpeta limpia", B),
    (".specify/memory/constitution.md", A),
    ("specs/NNN-…/ (×4): spec.md con Clarifications, plan.md, research.md, data-model.md, contracts/, "
     "quickstart.md, tasks.md, checklists/ (si se usan) y analysis/ con los informes", AMBOS),
    ("docs/memoria.md, docs/agrupamiento.md y docs/trazabilidad.md completos (sin «pendiente»)", AMBOS),
    (".git/ con el historial completo", A),
]]
h.append(P("Demo2SDD_GXX.zip (§8.2)", "h2"))
h += [casilla(t, q) for t, q in [
    ("Vídeos .mp4 con los escenarios de las cuatro specs y de la comparación con el legacy", AMBOS),
    ("Página HTML de apoyo que enlaza los vídeos", B),
]]
h.append(P("Comprobaciones globales", "h2"))
h += [casilla(t, q) for t, q in [
    ("Los dos zip suman ≤ 100 MB", A),
    ("Ninguno contiene node_modules, target, build, .next, legacy/ ni SECRETS.local.md", B),
    ("Etiquetas: v0-analisis, 001–004-clarify y 001–004-implementada", A),
    ("Cuatro issues, cuatro PR aprobadas por el otro integrante, con comentarios", AMBOS),
    ("Toda regla P0 de Catálogo y Carrito tiene prueba y estado en trazabilidad.md", AMBOS),
    ("CI en verde en main en el último commit", A),
    ("Memoria: §7 con el esfuerzo real de cada uno y §8 con el uso responsable de la IA", AMBOS),
    ("Entregados en Moodle los dos zip y la URL del repositorio", AMBOS),
]]
h.append(Spacer(1, 10))

# Anexo
h.append(P("Anexo A · Comandos de referencia", "h1"))
h.append(tabla([
    ["Para qué", "Comando"],
    ["Copiar y verificar el legacy", c("bash tools/preparar-legacy.sh /ruta/a/BookStoreNuevoOpencode")],
    ["Arrancar el legacy (desde una copia aparte)", c("docker compose up -d --build") + " → http://localhost:8088"],
    ["Fase 1", c("/code-modernization:modernize-assess BookStore") + "<br/>" +
     c("/code-modernization:modernize-map BookStore") + "<br/>" +
     c("/code-modernization:modernize-extract-rules BookStore \"&lt;patrón&gt;\"")],
    ["Ciclo de cada spec", c("/speckit-specify") + " → " + c("/speckit-clarify") + " → " + c("/speckit-plan") +
     " → " + c("/speckit-tasks") + " → " + c("/speckit-analyze") + " → " + c("/speckit-implement")],
    ["Etiquetar y publicar", c("git tag 001-clarify && git push origin 001-clarify")],
    ["Regenerar este PDF", c("uv run --with reportlab python3 tools/generar_plan_trabajo.py")],
], [0.32, 0.68]))

doc = SimpleDocTemplate(str(SALIDA), pagesize=A4, leftMargin=2 * cm, rightMargin=2 * cm,
                        topMargin=1.8 * cm, bottomMargin=2 * cm,
                        title="Plan de trabajo · Práctica SDD II · BookStore",
                        author="aggg15 y abcb5-ua", subject="Fases, reparto y verificaciones")
doc.build(h, onFirstPage=pie, onLaterPages=pie)
print(f"Generado {SALIDA.relative_to(RAIZ)}")
