"""Cliente HTTP mínimo para el legacy WebRatio en ejecución (revisión de reglas P0).

Uso como módulo: s = Sesion(); s.login(1); s.get(url); s.submit(html, form_id, campos, boton).
Las credenciales de demostración se leen de data.sql y no se imprimen nunca.
"""
import html as htmllib
import http.cookiejar
import os
import re
import urllib.parse
import urllib.request
import uuid

BASE = os.environ.get("BASE", "http://localhost:8089")  # instancia desechable, no la de 8088
RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
DATA = os.environ.get("DATA_SQL", os.path.join(RAIZ, "legacy", "BookStore", "WEB-INF", "descr", "sql", "data.sql"))


def credencial(oid):
    for linea in open(DATA, encoding="utf-8", errors="replace"):
        m = re.search(r'INSERT INTO "APP"\."USER" .*VALUES \(%d, \'([^\']*)\', \'([^\']*)\'' % oid, linea)
        if m:
            return m.group(1), m.group(2)
    raise SystemExit("usuario %d no encontrado" % oid)


def multipart(campos):
    limite = "----wr" + uuid.uuid4().hex
    partes = []
    for k, v in campos:
        partes.append(
            "--%s\r\nContent-Disposition: form-data; name=\"%s\"\r\n\r\n%s\r\n" % (limite, k, v)
        )
    partes.append("--%s--\r\n" % limite)
    return "".join(partes).encode("utf-8"), "multipart/form-data; boundary=" + limite


class Sesion:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))
        self.url = None

    def get(self, ruta):
        url = ruta if ruta.startswith("http") else BASE + "/" + ruta.lstrip("/")
        r = self.op.open(url)
        self.url = r.geturl()
        return r.read().decode("utf-8", "replace")

    def form(self, pagina, form_id):
        m = re.search(r'<form[^>]*id="%s"[^>]*action="([^"]*)"(.*?)</form>' % form_id, pagina, re.S)
        if not m:
            raise SystemExit("formulario %s no encontrado" % form_id)
        accion, cuerpo = m.group(1), m.group(2)
        ocultos = []
        for tag in re.findall(r"<input\b[^>]*>", cuerpo):
            n = re.search(r'name="([^"]*)"', tag)
            t = re.search(r'type="([^"]*)"', tag)
            if not n or (t and t.group(1) in ("submit", "button", "image", "file")):
                continue
            if t and t.group(1) in ("checkbox", "radio") and "checked" not in tag:
                continue
            v = re.search(r'value="([^"]*)"', tag)
            ocultos.append((n.group(1), htmllib.unescape(v.group(1)) if v else ""))
        for nombre, opciones in re.findall(r'<select[^>]*name="([^"]*)"[^>]*>(.*?)</select>', cuerpo, re.S):
            sel = re.search(r'<option[^>]*value="([^"]*)"[^>]*selected', opciones) or re.search(r'<option[^>]*value="([^"]*)"', opciones)
            ocultos.append((nombre, htmllib.unescape(sel.group(1)) if sel else ""))
        for nombre, valor in re.findall(r'<textarea[^>]*name="([^"]*)"[^>]*>(.*?)</textarea>', cuerpo, re.S):
            ocultos.append((nombre, htmllib.unescape(valor)))
        return accion, ocultos

    def submit(self, pagina, form_id, campos, boton, valor_boton="Login"):
        accion, ocultos = self.form(pagina, form_id)
        nombres = {k for k, _ in campos}
        datos = [(k, v) for k, v in ocultos if k not in nombres] + list(campos) + [("button:" + boton, valor_boton)]
        cuerpo, tipo = multipart(datos)
        req = urllib.request.Request(BASE + accion, data=cuerpo, headers={"Content-Type": tipo, "Origin": BASE, "Referer": self.url or BASE + "/"})
        r = self.op.open(req)
        self.url = r.geturl()
        return r.read().decode("utf-8", "replace")

    def login(self, oid):
        u, p = credencial(oid)
        home = self.get("page14.do")
        res = self.submit(home, "page14FormBean", [("fld31", u), ("fld32", p)], "ln103")
        return "Logout" in res or "logout" in res


def texto(pagina):
    """Texto visible aproximado, para buscar importes y mensajes."""
    t = re.sub(r"<script.*?</script>|<style.*?</style>", " ", pagina, flags=re.S)
    t = re.sub(r"<[^>]+>", " ", t)
    return re.sub(r"\s+", " ", htmllib.unescape(t))
