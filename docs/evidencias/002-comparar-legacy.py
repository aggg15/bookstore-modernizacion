"""002 · quickstart §2 (T031): compara la ficha de los 60 libros con la del legacy en ejecución.

Por libro: precio de lista, descuento, precio de venta, categoría y número de comentarios y reseñas.
Solo hace GET y no inicia sesión. Legacy con legacy/BookStore/compose.yaml (sin escribir en la carpeta).

Uso: python3 -I docs/evidencias/002-comparar-legacy.py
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
FICHA = ("/page21.do?kcond4.att60={id}&pwu8.sortCriteria=att10%3AA&hinu1.sortCriteria=att19%3AA"
         "&var6=true&pwu7.sortCriteria=att10%3AA&link=ln67&var10=false&sp=page14")

op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor())


def texto(url):
    p = op.open(url).read().decode("utf-8", "replace")
    p = re.sub(r"<(script|style)\b.*?</\1>", " ", p, flags=re.S)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", p))).strip()


def legacy(libro_id):
    t = texto(LEGACY + FICHA.format(id=libro_id))
    m = re.search(r"list price € ([\d.]+) discount € ([\d.]+) price € ([\d.]+)", t)
    c = re.search(r"category (.*?) # comments (\d+) # rewiews (\d+)", t)
    if not m or not c:
        raise SystemExit(f"Libro {libro_id}: no se reconoce la ficha del legacy")
    return {"lista": m.group(1), "descuento": m.group(2), "venta": m.group(3),
            "categoria": c.group(1).strip(), "comentarios": int(c.group(2)), "resenas": int(c.group(3))}


def nueva(libro_id):
    f = json.loads(op.open(f"{NUEVA}/api/catalogo/libros/{libro_id}").read())
    i = f["importes"]
    return {"lista": i["precioLista"], "descuento": i["descuento"], "venta": i["precioVenta"],
            "categoria": (f["categoria"] or {}).get("nombre", ""), "comentarios": f["numComentarios"],
            "resenas": f["numResenas"], "ahorro": i["ahorro"]}


op.open(LEGACY + "/")  # sesión de WebRatio
ids = [l["id"] for l in json.loads(op.open(f"{NUEVA}/api/catalogo/libros?pagina=0&q=").read())["elementos"]]
total = json.loads(op.open(f"{NUEVA}/api/catalogo/libros?q=").read())["totalPaginas"]
for p in range(1, total):
    ids += [l["id"] for l in json.loads(op.open(f"{NUEVA}/api/catalogo/libros?pagina={p}&q=").read())["elementos"]]

print(f"Legacy: {LEGACY}   Pila nueva: {NUEVA}   Libros: {len(ids)}\n")
diferencias = 0
for libro_id in sorted(ids):
    a, b = legacy(libro_id), nueva(libro_id)
    distintos = [k for k in a if a[k] != b[k]]
    diferencias += bool(distintos)
    if libro_id in (1, 2, 11) or distintos:
        print(f"{'✘' if distintos else '✔'} libro {libro_id}: legacy € {a['lista']} · € {a['descuento']} · € {a['venta']}"
              f" · {a['comentarios']} com. · {a['resenas']} res. | nueva {b['lista']} · {b['descuento']} % · {b['venta']}"
              f" · ahorro {b['ahorro']}" + (f"  DIFERENCIAS: {distintos}" if distintos else ""))
print(f"\n{len(ids) - diferencias} de {len(ids)} libros coinciden en precio de lista, descuento, precio de venta,"
      " categoría y recuentos.")
sys.exit(1 if diferencias else 0)
