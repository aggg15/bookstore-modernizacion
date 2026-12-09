"""Comprobación cruzada de reglas P0 de 002 y 004 (las revisa abcb5-ua): RULE-001, RULE-010, RULE-022 y RULE-026.

Solo lee y crea carritos; no modifica el catálogo. Ejecutar antes que catalogo.py.
"""
import re
import sys

sys.path.insert(0, __import__("os").path.dirname(__file__))
from wr import Sesion, texto  # noqa: E402
from carrito import anadir, linea, nueva, ver  # noqa: E402


def precios(s, libro):
    m = re.search(r"list price (.*?) discount (.*?) price (.*?) description",
                  texto(s.get("page21.do?kcond4.att60=%d&link=ln67&sp=page14" % libro)))
    return m.groups() if m else None


def main():
    print("== Comprobación cruzada (P0 de 002 y 004)")
    v = Sesion()
    print("  RULE-001, RULE-026 · libro 1 (lista, descuento, precio):", precios(v, 1))
    print("  RULE-001, RULE-026 · libro 2 (lista, descuento, precio):", precios(v, 2))
    p = v.get("page21.do?kcond4.att60=1&link=ln67&sp=page14")
    print("  RULE-010 · visitante en la ficha: enlace a page4 («Buy»)=%s | «To buy our books please»=%s" % (
        "page4.do" in p, "To buy our books" in p))
    err = anadir(v, 1, "1")
    linea("RULE-010 · visitante llama directamente a page4.do (errores=%s)" % err, ver(v))
    s = nueva()
    anadir(s, 1, "2"); linea("RULE-022 · cliente antes del Logout", ver(s))
    s.get("lou4.do?link=ln2a&kcond4.att60=1&sp=page21")
    h = s.get("page14.do")
    print("  RULE-022 · tras el Logout: formulario de login=%s | «My Cart» visible=%s" % ("button:ln103" in h, "My Cart" in h))
    linea("RULE-022 · carrito tras el Logout", ver(s))


if __name__ == "__main__":
    main()
