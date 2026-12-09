"""Reglas P0 de 003 contra el legacy en ejecución: RULE-004, RULE-005, RULE-009, RULE-020 y RULE-021.

Cada escenario abre una sesión HTTP nueva con el cliente de demostración (OID 1), porque el carrito
pertenece a la sesión (RULE-022).
"""
import re
import sys

sys.path.insert(0, __import__("os").path.dirname(__file__))
from wr import Sesion, texto  # noqa: E402


def nueva(oid=1):
    s = Sesion()
    assert s.login(oid), "no se pudo iniciar sesión"
    return s


def anadir(s, libro, cantidad):
    """«Add To My Cart» (page4) del libro, con la cantidad tal cual se escribe en el formulario."""
    p = s.get("page4.do?fld3_slot=%d&kcond4.att60=%d&link=ln15&sp=page21" % (libro, libro))
    r = s.submit(p, "page4FormBean", [("fld2_locale", cantidad)], "ln51", "Add")
    return re.findall(r'class=" error"><ul><li>([^<]*)', r)


def ver(s):
    """Lee «My Cart»: total, líneas (oid y cantidad que lleva el botón) e importes mostrados."""
    p = s.get("miu13.do?link=ln47")
    t = texto(p)
    total = re.search(r"total amount (.*?) My Books", t)
    lineas = [
        {"oid": int(m.group(2)), "cantidad": int(m.group(1))}
        for m in re.finditer(
            r"miu12\.icp188=(-?\d+)&amp;link=ln20&amp;miu12\.icp187=add&amp;miu12\.icp186=(\d+)", p
        )
    ]
    cuerpo = t.split("quantity", 1)[1] if "My Books" in t else ""
    importes = re.findall(r"(€ -?[\d,]+\.\d\d|-€ [\d,]+\.\d\d)", cuerpo)
    vacio = re.search(r"total amount\s*$", t.strip()) is not None or (total is None and "total amount" in t)
    return {"total": total.group(1).strip() if total else ("(vacío)" if vacio else None), "lineas": lineas, "importes": importes}


def boton(s, oid, op, cantidad_enviada):
    """Botón «+» (add, ln20) o «−» (less, ln18). La cantidad de partida viaja en la petición (icp188)."""
    link = "ln20" if op == "add" else "ln18"
    s.get(
        "miu12.do?shells=shell%%3Amiu13&mc=miu13&fllbck=.sv1&miu12.icp188=%d&link=%s&miu12.icp187=%s"
        "&miu12.icp186=%d&var11=false&sp=page2" % (cantidad_enviada, link, op, oid)
    )


def my_cart(s):
    return "My Cart" in s.get("page14.do")


def linea(titulo, c):
    print("  %s: total=%s | líneas (oid, cantidad)=%s | importes mostrados=%s" % (
        titulo, c["total"], [(x["oid"], x["cantidad"]) for x in c["lineas"]], c["importes"]))


def main():
    print("== RULE-004, RULE-005, RULE-020 · libro 1 (26.67) ×2, libro 2 (63.075) ×1 y otra vez libro 1 ×1")
    s = nueva()
    anadir(s, 1, "2"); linea("libro 1 ×2", ver(s))
    anadir(s, 2, "1"); linea("+ libro 2 ×1", ver(s))
    anadir(s, 1, "1"); linea("+ libro 1 ×1 otra vez", ver(s))

    print("== RULE-005 · dos líneas del libro 2: cada una se muestra redondeada, el total no")
    s = nueva()
    anadir(s, 2, "1"); anadir(s, 2, "1"); linea("libro 2 ×1 + libro 2 ×1", ver(s))

    print("== RULE-009 · cantidad al añadir el libro 4 (precio 11.6865)")
    for q in ["", "0", "-3", "abc", "1.5"]:
        s = nueva()
        err = anadir(s, 4, q)
        c = ver(s)
        print("  cantidad %r: errores=%s | «My Cart» visible=%s" % (q, err, my_cart(s)), end="")
        linea("", c)

    print("== RULE-021 · botones + y −")
    s = nueva()
    anadir(s, 1, "3"); c = ver(s); l1 = c["lineas"][0]; linea("libro 1 ×3", c)
    boton(s, l1["oid"], "add", 3); linea("«+» sobre 3", ver(s))
    boton(s, l1["oid"], "less", 4); linea("«−» sobre 4", ver(s))
    anadir(s, 2, "1"); c = ver(s); linea("+ libro 2 ×1", c)
    l2 = [x for x in c["lineas"] if x["oid"] != l1["oid"]][0]
    boton(s, l2["oid"], "less", 1); linea("«−» sobre la línea de cantidad 1", ver(s))
    for q in (3, 2, 1):
        boton(s, l1["oid"], "less", q)
    linea("«−» hasta vaciar el carrito", ver(s))
    print("  «My Cart» visible con el carrito vacío:", my_cart(s))

    print("== RULE-021 · la cantidad de partida es la que se mostraba, no la guardada")
    s = nueva()
    anadir(s, 1, "5"); c = ver(s); l1 = c["lineas"][0]; linea("libro 1 ×5", c)
    boton(s, l1["oid"], "add", 2); linea("«+» enviando 2 como cantidad mostrada (otra pestaña)", ver(s))

    print("== RULE-021 con cantidad negativa (RULE-009) · «+» sobre −3")
    s = nueva()
    anadir(s, 1, "-3"); c = ver(s); linea("libro 1 ×−3", c)
    boton(s, c["lineas"][0]["oid"], "add", -3); linea("«+» sobre −3", ver(s))


if __name__ == "__main__":
    main()
