"""Reglas P0 de 001 contra el legacy en ejecución: RULE-017, RULE-016 y RULE-025.
Incluye también la segunda mitad de RULE-020 (003), que necesita cambiar el descuento de un libro.

MODIFICA DATOS (categorías y un libro): ejecutar solo contra una instancia desechable, nunca contra la
que se usa para las demás comprobaciones. Orden pensado para una base recién creada.
"""
import html
import re
import sys

sys.path.insert(0, __import__("os").path.dirname(__file__))
from wr import Sesion, texto  # noqa: E402
from carrito import anadir, linea, nueva, ver  # noqa: E402


def campo(p, nombre):
    m = re.search(r'name="%s"[^>]*value="([^"]*)"' % nombre, p)
    return html.unescape(m.group(1)) if m else None


def editar_categoria(s, c):
    return s.get("page5.do?link=ln77&pwu4.sortCriteria=att19%%3AA&sp=page5&pwu4.current.att62=%d&enu7.att62=%d" % (c, c))


def padre(s, c):
    q = editar_categoria(s, c)
    return "%d %s → padre %r" % (c, (campo(q, "fld8") or "").strip(), campo(q, "fld11"))


def categorias(s):
    return sorted(set(int(x) for x in re.findall(r"miu1\.icp135=(\d+)", html.unescape(s.get("page5.do")))))


def libros(s, c):
    m = re.search(r"# books (\d+)", texto(s.get("page9.do?link=ln22&kcond14.att62=%d&sp=page5" % c)))
    return int(m.group(1)) if m else None


def borrar(s, c, n, destino=None):
    """«Delete» de la lista de categorías. Con libros lleva a page59, donde se elige el destino."""
    r = s.get("miu1.do?link=ln10&miu1.icp135=%d&pwu4.sortCriteria=att19%%3AA&sp=page5&miu1.icp136=%d" % (c, n))
    pantalla = s.url.split("/")[-1].split("?")[0]
    opciones = None
    if destino is not None:
        sel = re.search(r'<select name="sfld12".*?</select>', r, re.S)
        opciones = re.findall(r'<option value="(\d*)"', sel.group(0)) if sel else None
        r = s.submit(r, "page59_miu1FormBean", [("sfld12", destino)], "ln232", "Save")
    errores = re.findall(r'class=" error"><ul><li>([^<]*)', r)
    return pantalla, opciones, errores, "An error occurred" in r


def categoria_en_ficha(v, libro):
    t = texto(v.get("page21.do?kcond4.att60=%d&link=ln67&sp=page14" % libro))
    m = re.search(r"category (.*?)# comments", t)
    return m.group(1).strip() if m else None


def main():
    print("== RULE-017 · páginas de la vista Administration (sv3)")
    for quien, oid in [("visitante", None), ("cliente, OID 1 (grupo 1)", 1), ("administrador, OID 2 (grupo 2)", 2)]:
        s = Sesion()
        if oid:
            assert s.login(oid)
        res = []
        for pg in ["page5", "page1", "page43", "page42"]:
            p = s.get(pg + ".do")
            t = re.search(r"<title>([^<]*)", p)
            res.append("%s → %s" % (pg, t.group(1).strip() if t else "?"))
        print("  %s: %s" % (quien, "; ".join(res)))

    a = Sesion()
    assert a.login(2)
    v = Sesion()
    v.get("page14.do")

    print("== RULE-016 · «Edit Parent» de 9 «Art» (hija de 1)")
    r = html.unescape(a.submit(editar_categoria(a, 9), "page5FormBean", [], "ln11", " Edit Parent Category"))
    ofrecidas = re.findall(r"okcu48\.do\?ocp3=(\d+)&", r)
    nombres = re.findall(r"category ([^<]*?) (?=category|$)", texto(r).split("Available Categories", 1)[-1] + " ")
    print("  ofrece %d categorías, ¿la propia 9?: %s | orden: %s" % (len(set(ofrecidas)), "9" in ofrecidas, nombres))

    print("== RULE-016 · ciclo: padre de 1 «Arts & Entertainment» = 9 «Art»")
    print("  antes:", padre(a, 1), "|", padre(a, 9))
    r = html.unescape(a.submit(editar_categoria(a, 1), "page5FormBean", [], "ln11", " Edit Parent Category"))
    r2 = a.get(re.findall(r'(okcu48\.do\?ocp3=9&[^"\'#]*)', r)[0])
    r3 = a.submit(r2, "page5FormBean", [], "ln24", "Save")
    print("  guardar: errores=%s | página de error=%s" % (re.findall(r'class=" error"><ul><li>([^<]*)', r3), "An error occurred" in r3))
    print("  después:", padre(a, 1), "|", padre(a, 9))
    h = v.get("page14.do")
    th = texto(h)
    print("  portada pública: página de error=%s | lista «Art» y «Arts & Entertainment»=%s" % (
        "An error occurred" in h, bool(re.search(r"\bArt\b(?! &)", th)) and "Arts & Entertainment" in th))

    print("== RULE-025 · baja de categorías")
    print("  antes:", categorias(a), "| libros: 9 Art=%s, 8 Architecture=%s, 10 Graphic Design=%s" % (libros(a, 9), libros(a, 8), libros(a, 10)))
    print("  -- 10 «Graphic Design» (6 libros) con destino 8 «Architecture»")
    pantalla, opciones, errores, fallo = borrar(a, 10, 6, "8")
    print("  pantalla=%s | destinos ofrecidos=%s | ¿incluye 10?=%s | errores=%s | página de error=%s" % (
        pantalla, opciones, "10" in (opciones or []), errores, fallo))
    print("  después:", categorias(a), "| libros 8 =", libros(a, 8))
    print("  -- 9 «Art» (6 libros) sin elegir destino («No selection»)")
    pantalla, opciones, errores, fallo = borrar(a, 9, 6, "")
    print("  pantalla=%s | errores=%s | página de error=%s" % (pantalla, errores, fallo))
    print("  después:", categorias(a), "|", padre(a, 1))
    for b in (3, 4, 22, 23, 24, 25):  # libros de 9 en data.sql
        print("  libro %d: categoría en la ficha pública = %r" % (b, categoria_en_ficha(v, b)))
    print("  -- 7 «Nonfiction» (raíz, 0 libros, hijas 23 y 24)")
    pantalla, _, errores, fallo = borrar(a, 7, 0)
    print("  pantalla=%s | errores=%s | página de error=%s" % (pantalla, errores, fallo))
    print("  después:", categorias(a), "|", padre(a, 23), "|", padre(a, 24))

    print("== RULE-020 · la línea conserva el precio del momento (libro 6: lista 25, descuento 2.6)")
    c = nueva()
    anadir(c, 6, "1"); linea("cliente añade libro 6 ×1", ver(c))
    r = a.get("miu21.do?link=ln53&miu21.icp16=8&miu21.icp15=6&sp=page43")
    print("  el formulario de edición precarga «authors list»: %r" % campo(r, "fld23"))
    autor = re.search(r"Authors name (.*?) View", texto(v.get("page21.do?kcond4.att60=6&link=ln67&sp=page14"))).group(1)
    r2 = a.submit(r, "page43FormBean", [("fld19_locale", "50"), ("fld23", autor)], "ln59", "Save")
    print("  administrador guarda descuento 50: errores=%s" % re.findall(r'class=" error"><ul><li>([^<]*)', r2))
    m = re.search(r"list price (.*?) discount (.*?) price (.*?) description", texto(v.get("page21.do?kcond4.att60=6&link=ln67&sp=page14")))
    print("  ficha pública del libro 6:", m.groups() if m else None)
    linea("carrito del cliente tras el cambio", ver(c))
    anadir(c, 6, "1"); linea("cliente vuelve a añadir libro 6 ×1", ver(c))


if __name__ == "__main__":
    main()
