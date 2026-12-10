"""SC-003 de 001 (T040): compara con el legacy en ejecución los destacados, los libros de «Art» y sus
categorías relacionadas que devuelve la pila nueva detrás del proxy.

Solo hace peticiones GET y no inicia sesión: se puede ejecutar contra la instancia de
http://localhost:8088 (legacy/BookStore/compose.yaml, que no escribe en la carpeta del legacy).

Uso: python3 -I docs/evidencias/001-comparar-legacy.py
     LEGACY=http://localhost:8088  NUEVA=http://localhost:8000  (valores por defecto)
"""
import html
import json
import os
import re
import sys
import urllib.request

sys.stdout.reconfigure(encoding="utf-8")
LEGACY = os.environ.get("LEGACY", "http://localhost:8088")
NUEVA = os.environ.get("NUEVA", "http://localhost:8000")
ART = 9
# Enlaces del legacy (page14: portada con el árbol; page16: relacionadas). Mismos parámetros que genera WebRatio.
ORDEN = "pwu8.sortCriteria=att10%3AA&hinu1.sortCriteria=att19%3AA&pwu7.sortCriteria=att10%3AA"
URL_ART = f"/page14.do?hinu1.current.att62={ART}&rcond5.att62={ART}&{ORDEN}&var6=false&link=ln58&var10=true&sp=page14"
URL_REL = f"/page16.do?rcond8.att62={ART}&{ORDEN}&var6=true&link=ln63&var10=false&sp=page14"

op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor())


def leer(url):
    return op.open(url).read().decode("utf-8", "replace")


def texto(pagina):
    pagina = re.sub(r"<(script|style)\b.*?</\1>", " ", pagina, flags=re.S)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", pagina))).strip()


def entre(t, inicio, fin):
    i = t.index(inicio) + len(inicio)
    return t[i:t.index(fin, i)].strip()


def titulos_legacy(fragmento, conocidos):
    """El legacy pinta los títulos seguidos; se separan con los títulos conocidos, en su orden."""
    encontrados, resto = [], fragmento
    while resto:
        t = next((c for c in conocidos if resto.startswith(c)), None)
        if t is None:
            raise SystemExit(f"Título no reconocido en el legacy: {resto[:60]!r}")
        encontrados.append(t)
        resto = resto[len(t):].lstrip()
    return encontrados


def api(ruta):
    return json.loads(leer(NUEVA + "/api/catalogo" + ruta))


leer(LEGACY + "/")  # sesión de WebRatio
portada = texto(leer(LEGACY + "/"))
art = texto(leer(LEGACY + URL_ART))
relacionadas = texto(leer(LEGACY + URL_REL))

nueva_destacados = [l["titulo"] for l in api("/destacados")]
nueva_art = [l["titulo"] for l in api(f"/categorias/{ART}/libros?pagina=0")["elementos"]]
nueva_rel = [c["nombre"] for c in api(f"/categorias/{ART}")["relacionadas"]]

comparaciones = [
    ("Destacados (RULE-028)", titulos_legacy(entre(portada, "Highlighted Books title", "Login"), sorted(nueva_destacados, key=len, reverse=True)), nueva_destacados),
    ("Libros de «Art» (RULE-030, RULE-031)", titulos_legacy(entre(art, "Book List title", "Login"), sorted(nueva_art, key=len, reverse=True)), nueva_art),
    ("Relacionadas de «Art» (FR-006)", [c.strip() for c in entre(relacionadas + " FIN", "Related Categories", "FIN").split("category") if c.strip()], nueva_rel),
]

fallos = 0
print(f"Legacy: {LEGACY}   Pila nueva: {NUEVA}\n")
for nombre, legacy, nueva in comparaciones:
    igual = legacy == nueva
    fallos += not igual
    print(f"{'✔' if igual else '✘'} {nombre}: {len(legacy)} en el legacy, {len(nueva)} en la pila nueva")
    for i, (a, b) in enumerate(zip(legacy + [""] * len(nueva), nueva + [""] * len(legacy))):
        if i >= max(len(legacy), len(nueva)):
            break
        print(f"   {'=' if a == b else '≠'} {a}" + ("" if a == b else f"  |  {b}"))
print("\nSC-003:", "coinciden" if not fallos else f"{fallos} diferencias")
sys.exit(1 if fallos else 0)
