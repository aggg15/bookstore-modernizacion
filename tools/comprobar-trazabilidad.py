"""Comprueba docs/trazabilidad.md contra las reglas, las pruebas, las tareas y el historial de Git.

1. Cada regla de BUSINESS_RULES.md tiene al menos una fila, con su prioridad y un estado válido.
2. Cada fila P0 que no está descartada cita al menos una prueba.
3. Cada prueba citada como `Clase` · «nombre» existe con ese nombre en el código.
4. En «De la regla al commit», cada tarea existe y está hecha, cada commit existe y cita la tarea, y cada P0
   tiene una prueba anterior a la implementación que la completa (constitución III).

Uso: python3 tools/comprobar-trazabilidad.py      (sale con 1 si algo no cuadra; necesita el historial)
"""
import pathlib
import re
import subprocess
import sys

sys.stdout.reconfigure(encoding="utf-8")
RAIZ = pathlib.Path(__file__).resolve().parent.parent
TRAZA = (RAIZ / "docs/trazabilidad.md").read_text(encoding="utf-8")
REGLAS = (RAIZ / "analysis/BookStore/BUSINESS_RULES.md").read_text(encoding="utf-8")
ESTADOS = ("Conserva", "Cambio intencionado", "Corregida", "Descartada")
fallos = []


def git(*a):
    return subprocess.run(["git", "-C", str(RAIZ), *a], capture_output=True, text=True, encoding="utf-8")


def tareas(texto):
    """T003, T014–T016 → {T003, T014, T015, T016}"""
    r = set()
    for a, b in re.findall(r"T(\d{3})(?:–T(\d{3}))?", texto):
        r |= {f"T{n:03d}" for n in range(int(a), int(b or a) + 1)}
    return r


def plano(t):
    return re.sub(r"\s+", " ", t.replace('\\"', '"'))


matriz, _, cadena = TRAZA.partition("## De la regla al commit")
filas = [[c.strip() for c in l.strip("| \n").split(" | ")] for l in matriz.splitlines() if l.startswith("| RULE-")]

# 1 y 2
prioridad = dict(re.findall(r"^\| (RULE-\d{3}) \|[^|]+\|[^|]+\| (P\d) \|", REGLAS, re.M))
for regla, p in prioridad.items():
    suyas = [f for f in filas if f[0] == regla]
    if not suyas:
        fallos.append(f"{regla} no tiene fila")
    for f in suyas:
        if f[1] != p:
            fallos.append(f"{regla}: prioridad {f[1]}, y en BUSINESS_RULES.md es {p}")
        if not any(e in f[4] for e in ESTADOS):
            fallos.append(f"{regla} ({f[2]}): sin estado válido")
        if p == "P0" and "Descartada" not in f[4] and "`" not in f[3]:
            fallos.append(f"{regla} ({f[2]}): P0 sin prueba")

# 3
ficheros = {}
for carpeta in ("backend/src/test", "frontend/src", "frontend/e2e"):
    for f in (RAIZ / carpeta).rglob("*"):
        if f.suffix in (".java", ".ts", ".tsx"):
            ficheros[f.name] = ficheros[f.stem] = plano(f.read_text(encoding="utf-8"))
citadas = 0
for f in filas:
    clase = None
    # Los nombres pueden llevar comillas angulares dentro: se toma hasta la » que equilibra.
    for m in re.finditer(r"`([\w.-]+)`|«", f[3]):
        if m[1]:
            clase = m[1] if m[1] in ficheros else clase if m[1].endswith(".py") else None
            continue
        if clase is None or f[3][:m.start()].count("«") > f[3][:m.start()].count("»"):
            continue
        n, i = 1, m.end()
        while n and i < len(f[3]):
            n += {"«": 1, "»": -1}.get(f[3][i], 0)
            i += 1
        antes = f[3][:m.start()].rstrip()
        if not antes.endswith(("·", ",", "»", "y")):
            continue
        nombre = plano(f[3][m.end():i - 1])
        citadas += 1
        # «…» abrevia el nombre: cada trozo tiene que estar en el fichero.
        if not all(t.strip() in ficheros[clase] for t in nombre.split("…") if t.strip()):
            fallos.append(f"{f[0]} ({f[2]}): «{nombre}» no está en {clase}")

# 4
eslabones = 0
hechas = {}
for t in (RAIZ / "specs").glob("*/tasks.md"):
    hechas[t.parent.name[:3]] = set(re.findall(r"^- \[[xX]\] (T\d{3})", t.read_text(encoding="utf-8"), re.M))
for l in cadena.splitlines():
    if not l.startswith("| RULE-"):
        continue
    regla, spec, *lados = [c.strip() for c in l.strip("| \n").split(" | ")]
    commits = []
    for lado in lados:
        commits.append([])
        for grupo, h in re.findall(r"((?:\d{3} )?T\d{3}[^`]*?) `([0-9a-f]{7})`", lado):
            eslabones += 1
            s = grupo[:3] if grupo[0].isdigit() else spec
            mensaje = git("log", "-1", "--format=%s", h)
            commits[-1].append(h)
            if mensaje.returncode:
                fallos.append(f"{regla} ({spec}): el commit {h} no existe")
            elif f"({s})" not in mensaje.stdout or not tareas(grupo) <= tareas(mensaje.stdout):
                fallos.append(f"{regla} ({spec}): {h} no cita {grupo}: {mensaje.stdout.strip()}")
            if not tareas(grupo) <= hechas[s]:
                fallos.append(f"{regla} ({spec}): {grupo} no está marcada en tasks.md")
    if prioridad.get(regla) == "P0" and len(commits) == 2 and all(commits):
        # Basta una prueba anterior a una implementación: la base (esquema, entidades) puede ir antes que ambas.
        if not any(git("merge-base", "--is-ancestor", p, i).returncode == 0 for p in commits[0] for i in commits[1]):
            fallos.append(f"{regla} ({spec}): ninguna prueba es anterior a la implementación que la completa")

print(f"{len(prioridad)} reglas ({sum(p == 'P0' for p in prioridad.values())} P0), {len(filas)} filas, "
      f"{citadas} pruebas citadas por su nombre y {eslabones} enlaces tarea → commit.")
for f in fallos:
    print("✗", f)
print("Todo cuadra." if not fallos else f"{len(fallos)} fallos.")
sys.exit(bool(fallos))
