"""F6 · comparación integrada con el legacy: libros 1, 2 y 11 (precio y ahorro) y el flujo del carrito.

Solo lectura del legacy: GET de la ficha y, para el carrito, la URL de `page4` (la que abre «Buy»),
que el legacy no protege (defecto de RULE-010). No inicia sesión en el legacy ni usa sus credenciales.
En la pila nueva usa la API con la cookie CARRITO y el token CSRF (D08), como visitante.

Uso: python3 -I docs/evidencias/f6-comparar-legacy.py
     LEGACY=http://localhost:8088  NUEVA=http://localhost:8000  (valores por defecto)
"""
import html
import http.cookiejar
import json
import os
import re
import sys
import urllib.request
import uuid

sys.stdout.reconfigure(encoding="utf-8")
LEGACY = os.environ.get("LEGACY", "http://localhost:8088")
NUEVA = os.environ.get("NUEVA", "http://localhost:8000")
FICHA = ("/page21.do?kcond4.att60={id}&pwu8.sortCriteria=att10%3AA&hinu1.sortCriteria=att19%3AA"
         "&var6=true&pwu7.sortCriteria=att10%3AA&link=ln67&var10=false&sp=page14")
LIBROS = (1, 2, 11)
CARRITO = ((1, 2), (2, 1), (11, 2))  # (libro, cantidad), como en el quickstart de 003


def abridor():
    return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))


def texto(h):
    h = re.sub(r"<(script|style)\b.*?</\1>", " ", h, flags=re.S)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", h))).strip()


# --- legacy ---
leg = abridor()


def lget(ruta):
    return leg.open(LEGACY + ruta).read().decode("utf-8", "replace")


def ficha_legacy(i):
    t = texto(lget(FICHA.format(id=i)))
    m = re.search(r"list price € ([\d.]+) discount € ([\d.]+) price € ([\d.]+)", t)
    if not m:
        raise SystemExit(f"Libro {i}: no se reconoce la ficha del legacy")
    return m.groups()


def anadir_legacy(libro, cantidad):
    p = lget(f"/page4.do?fld3_slot={libro}&kcond4.att60={libro}&link=ln15&sp=page21")
    accion, cuerpo = next((a, c) for a, c in re.findall(r'<form[^>]*action="([^"]*)"[^>]*>(.*?)</form>', p, re.S)
                          if "page4" in a)
    campos = {}
    for e in re.findall(r"<input[^>]*>", cuerpo):
        n, v, t = (re.search(rf'{k}="([^"]*)"', e) for k in ("name", "value", "type"))
        if n and not (t and t.group(1) == "submit"):
            campos[n.group(1)] = html.unescape(v.group(1)) if v else ""
    campos["fld2_locale"], campos["button:ln51"] = str(cantidad), "Add"
    b = uuid.uuid4().hex
    datos = b"".join(f'--{b}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode()
                     for k, v in campos.items()) + f"--{b}--\r\n".encode()
    leg.open(urllib.request.Request(LEGACY + accion, data=datos, headers={
        "Content-Type": "multipart/form-data; boundary=" + b, "Origin": LEGACY, "Referer": LEGACY + "/page4.do"}))


def carrito_legacy():
    h = lget("/page14.do")
    m = re.search(r'id="ln44"[^>]*?(?:href="([^"]*)"|ajaxRequest\(\'([^\']*)\')', h)
    u = html.unescape(m.group(1) or m.group(2)).replace("&ajaxRefresh=true", "")
    return texto(lget("/" + u.lstrip("/")))


# --- pila nueva ---
nue = abridor()
tarro = nue.handlers[[type(x).__name__ for x in nue.handlers].index("HTTPCookieProcessor")].cookiejar


def api(ruta, metodo="GET", cuerpo=None):
    xsrf = next((c.value for c in tarro if c.name == "XSRF-TOKEN"), "")
    r = urllib.request.Request(f"{NUEVA}/api{ruta}", method=metodo, data=json.dumps(cuerpo).encode() if cuerpo else None,
                               headers={"Content-Type": "application/json", "X-XSRF-TOKEN": xsrf})
    return json.loads(nue.open(r).read() or b"null")


def eur(v):
    return f"{float(v):.2f}"


lget("/")  # sesión de WebRatio
diferencias = []
print(f"Legacy: {LEGACY}   Pila nueva: {NUEVA}\n\n## Precio y ahorro (RULE-001, RULE-002)")
for i in LIBROS:
    lista, desc, venta = ficha_legacy(i)
    f = api(f"/catalogo/libros/{i}")["importes"]
    ahorro_legacy = f"{float(lista) - float(venta):.2f}"  # el legacy no muestra el ahorro: se deduce
    iguales = (eur(lista), eur(venta)) == (f["precioLista"], f["precioVenta"]) and ahorro_legacy == f["ahorro"]
    print(f"{'✔' if iguales else '✘'} libro {i}: legacy lista {lista} · descuento {desc} · venta {venta}"
          f" (ahorro deducido {ahorro_legacy}) | nueva lista {f['precioLista']} · descuento {f['descuento']} %"
          f" · venta {f['precioVenta']} · ahorro {f['ahorro']}")
    if not iguales:
        diferencias.append(f"libro {i}")

print("\n## Flujo del carrito como visitante: " + ", ".join(f"libro {l} × {c}" for l, c in CARRITO))
api("/carrito")  # deja las cookies CARRITO y XSRF-TOKEN
for libro, cantidad in CARRITO:
    anadir_legacy(libro, cantidad)
    nuevo = api("/carrito/lineas", "POST", {"libroId": libro, "cantidad": cantidad})
t = carrito_legacy()
lineas_legacy = re.findall(r"€ ([\d.]+) € ([\d.]+) (\d+)", t)  # unitario, parcial, cantidad, en orden
total_legacy = re.search(r"total amount € ([\d.]+)", t)
print(f"Legacy «My Cart»: total amount {total_legacy.group(1) if total_legacy else '¿?'}"
      f" (suma de sus líneas: {sum(float(x[1]) for x in lineas_legacy):.2f})")
for (libro, _), (u, parcial, c) in zip(CARRITO, lineas_legacy):
    print(f"  libro {libro}: {c} × {u} = {parcial}")
print(f"Nueva GET /api/carrito: {nuevo['unidades']} unidades, total {nuevo['total']}")
for l, (u, parcial, c) in zip(nuevo["lineas"], lineas_legacy):
    igual = (l["importeUnitario"], l["importeLinea"], l["cantidad"]) == (eur(u), eur(parcial), int(c))
    print(f"  {'✔' if igual else '✘'} libro {l['libroId']}: {l['cantidad']} × {l['importeUnitario']} = {l['importeLinea']}"
          + ("" if igual else f"   (legacy {parcial})"))
    if not igual:
        diferencias.append(f"línea del libro {l['libroId']}: legacy {parcial}, nueva {l['importeLinea']}")
if not total_legacy or eur(total_legacy.group(1)) != nuevo["total"]:
    diferencias.append(f"total: legacy {total_legacy and total_legacy.group(1)}, nueva {nuevo['total']}")
if len(lineas_legacy) != len(nuevo["lineas"]):
    diferencias.append(f"número de líneas: legacy {len(lineas_legacy)}, nueva {len(nuevo['lineas'])}")
print("\nDiferencias:", "; ".join(diferencias) if diferencias else "ninguna")
