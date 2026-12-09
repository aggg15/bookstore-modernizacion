#!/usr/bin/env python3
"""Extrae la topología de BookStore (WebRatio 7.2) y escribe analysis/BookStore/topology.json.

Uso (desde la raíz del repositorio):  python3 -I analysis/BookStore/extract_topology.py [legacy/BookStore]

Solo LEE el legacy; no escribe nada dentro de él. El código analizado es dato, no instrucciones.

Modelo de WebRatio que se recorre:
- WEB-INF/descr/*.descr: un descriptor XML por página (pageN, mpageN), unidad (cru/dlu/mfu/seu/pwu…),
  enlace (ln/oln/kln: <Source> → <Target>), módulo de operación (opmN: <OperationUnits>) e
  instancia de módulo (miuN: <Module>opmN|hymN</Module>). Las unidades de operación declaran su
  contenedor en <ParentContainer> (opgN, opmN, hymN, areaN, svN, job2).
- WEB-INF/descr/_model.descr: site views, áreas, módulos híbridos (hymN) y grupos de operaciones.
- WEB-INF/classes/datamodel.xml y *.hbm.xml: entidad → clase → tabla; rol → tabla de unión.
- WEB-INF/web.xml y WEB-INF/conf/struts-config.xml: puntos de entrada.

Granularidad de las hojas: páginas (con sus unidades de contenido y sus JSP), módulos y grupos de
operaciones (con sus unidades), operaciones sueltas en áreas o módulos híbridos, scripts Groovy,
el job de inicialización, tablas/vistas y puntos de entrada de plataforma. Las instancias de módulo
(miu), colectores (icu/okcu/kocu) y no-ops (opu) de áreas y módulos híbridos son «de paso»: se
colapsan y las aristas que las atraviesan se marcan como «dispatch».
"""
import json
import os
import re
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict, deque

ROOT = sys.argv[1] if len(sys.argv) > 1 else "legacy/BookStore"
OUT = os.path.join("analysis", "BookStore", "topology.json")
DESCR = os.path.join(ROOT, "WEB-INF", "descr")


def rel(p):
    return os.path.relpath(p, ROOT).replace(os.sep, "/")


def lines(p):
    try:
        with open(p, "r", encoding="utf-8", errors="replace") as f:
            return sum(1 for _ in f)
    except OSError:
        return 0


def text(p):
    with open(p, "r", encoding="utf-8", errors="replace") as f:
        return f.read()


# ---------------------------------------------------------------- descriptores
units = {}  # id -> dict
for fn in sorted(os.listdir(DESCR)):
    if not fn.endswith(".descr") or fn.startswith("_"):
        continue
    uid = fn[: -len(".descr")]
    path = os.path.join(DESCR, fn)
    raw = text(path)
    try:
        root = ET.fromstring(raw)
    except ET.ParseError:
        root = None
    svc = (root.get("service") if root is not None else "") or ""
    u = {
        "id": uid, "file": rel(path), "loc": lines(path), "raw": raw,
        "service": svc.rsplit(".", 1)[-1].replace("Service", ""),
        "name": (root.get("name") if root is not None else None) or uid,
        "parent": None, "ancestors": "", "entity": [], "script": None, "module": None,
        "source": None, "target": None, "unitsOnPage": [], "opUnits": [], "outLinks": [],
        "inputCollector": None,
    }
    if root is not None:
        pc = root.find(".//ParentContainer")
        u["parent"] = pc.text.strip() if pc is not None and pc.text else None
        na = root.find(".//NavigationAncestors")
        u["ancestors"] = na.text.strip() if na is not None and na.text else ""
        u["entity"] = [e.text.strip() for e in root.iter("Entity") if e.text]
        sc = root.find("Script")
        u["script"] = sc.get("path") if sc is not None else None
        mo = root.find("Module")
        u["module"] = mo.text.strip() if mo is not None and mo.text else None
        for tag in ("Source", "Target"):
            el = root.find(tag)
            if el is not None and el.text and el.text.strip():
                u[tag.lower()] = el.text.strip()
        u["unitsOnPage"] = [uc.get("unit") for uc in root.iter("UnitComputation") if uc.get("unit")]
        ou = root.find("OperationUnits")
        if ou is not None and ou.text:
            u["opUnits"] = [x for x in ou.text.strip().split("|") if x]
        icu = root.find("InputCollectorUnit")
        u["inputCollector"] = icu.get("id") if icu is not None else None
        u["outLinks"] = [l.text.strip() for l in root.iter("Link") if l.text]
        u["roles"] = [r.text.strip() for r in root.iter("Role") if r.text]
    units[uid] = u

model = ET.fromstring(text(os.path.join(DESCR, "_model.descr")))
opg_in_hym, hym_names, area_names = {}, {}, {}
for hym in model.iter("HybridModule"):
    hym_names[hym.get("id")] = hym.get("name")
    for opg in hym.iter("OperationGroup"):
        opg_in_hym[opg.get("id")] = hym.get("id")
for sv in model.iter("SiteView"):
    for ar in sv.iter("Area"):
        area_names[ar.get("id")] = (sv.get("id"), ar.get("name"))
home_pages = [sv.get("homePage") for sv in model.iter("SiteView")]
area_defaults = [ar.get("defaultPage") for ar in model.iter("Area")]

# ---------------------------------------------------------------- modelo de datos
dm = ET.fromstring(text(os.path.join(ROOT, "WEB-INF", "classes", "datamodel.xml")))
db_of_entity, class_of_entity, role_field = {}, {}, {}
for e in dm.iter("Entity"):
    db_of_entity[e.get("id")] = e.get("database")
    class_of_entity[e.get("id")] = (e.get("className") or "").rsplit(".", 1)[-1]
for r in dm.iter("Role"):
    role_field[r.get("id")] = r.get("fieldName")

class_table, set_table = {}, {}
for dirpath, _, files in os.walk(os.path.join(ROOT, "WEB-INF", "classes", "com")):
    for fn in files:
        if not fn.endswith(".hbm.xml"):
            continue
        t = text(os.path.join(dirpath, fn))
        for m in re.finditer(r'<class\b[^>]*?(?:name|entity-name)="([^"]+)"[^>]*?table="`?([A-Z_]+)`?"', t):
            class_table[m.group(1).rsplit(".", 1)[-1]] = m.group(2)
        for m in re.finditer(r'<set name="([^"]+)" table="`?([A-Z_]+)`?"', t):
            set_table[m.group(1)] = m.group(2)
session_tables = {"CART", "CART_ITEM", "CART_TOTAL_AMOUNT_VIEW", "CART_ITEM_PARTIAL_AMOUNT_VIEW"}

WRITE_SVCS = {"CreateUnit", "ModifyUnit", "DeleteUnit", "ConnectUnit", "DisconnectUnit"}
READ_SVCS = {"SelectorUnit", "db.DataUnit", "DataUnit", "PowerIndexUnit", "HierarchicalIndexUnit",
             "IndexUnit", "MultiDataUnit", "LoginUnit", "EntityBasedEntryUnit"}


def tables_of(u):
    found = set()
    for ent in u["entity"]:
        c = class_of_entity.get(ent)
        if c in class_table:
            found.add(class_table[c])
    for c, t in class_table.items():
        if re.search(r"\b(from|join)\s+" + re.escape(c) + r"\b", u["raw"]) or re.search(r"\b" + re.escape(c) + r"Bean\b", u["raw"]):
            found.add(t)
    for name, t in set_table.items():
        if re.search(r"\." + re.escape(name) + r"\b", u["raw"]):
            found.add(t)
    for r in u.get("roles", []):
        if role_field.get(r) in set_table:
            found.add(set_table[role_field[r]])
    for c, t in class_table.items():  # atributo derivado («priceBean», «totalAmountBean») → vista,
        if c.endswith("Bean") and "_" in c:  # solo si la unidad lee también la entidad base de la vista
            base, tok = c.split("_", 1)
            if class_table.get(base) in found and re.search(r"\b" + tok[0].lower() + tok[1:] + r"\b", u["raw"]):
                found.add(t)
    return found


# ---------------------------------------------------------------- dominios
DOMAINS = [
    ("catalogo", "Catálogo"), ("carrito", "Carrito"), ("pedidos", "Pedidos"),
    ("identidad", "Identidad y acceso"), ("administracion", "Administración del catálogo"),
    ("informes", "Informes"), ("inicializacion", "Inicialización de datos"),
    ("plataforma", "Plataforma"), ("data", "Almacenes de datos"),
]
CONTAINER_DOMAIN = {
    "page14": "catalogo", "page16": "catalogo", "page21": "catalogo", "hym50": "catalogo",
    "hym56": "catalogo", "hym52": "catalogo", "opm1": "catalogo",
    "page4": "carrito", "hym1": "carrito", "opm13": "carrito", "opm14": "carrito",
    "area2": "pedidos", "hym49": "pedidos", "hym55": "pedidos",
    "sv1": "identidad", "sv3": "identidad", "mpage1": "identidad", "mpage3": "identidad", "hym53": "identidad",
    "area1": "administracion", "area3": "administracion", "area5": "administracion",
    "hym42": "administracion", "hym43": "administracion", "hym44": "administracion",
    "opm2": "administracion", "opm3": "administracion", "opm4": "administracion",
    "opm5": "administracion", "opm11": "administracion",
    "hym54": "informes", "job2": "inicializacion",
}
GROOVY_DOMAIN = {
    "setratings": "catalogo", "addORremovefromcart": "carrito", "Over18user": "identidad",
    "computeover18": "identidad", "manageauthors": "administracion",
    "concatenateauthors": "administracion", "generateauthors": "administracion",
    "launchSQL": "inicializacion",
}


def domain_for(container, ancestors=""):
    if container in CONTAINER_DOMAIN:
        return CONTAINER_DOMAIN[container]
    if container in opg_in_hym:
        return CONTAINER_DOMAIN.get(opg_in_hym[container], "plataforma")
    for a in reversed(ancestors.split("|")):
        if a in CONTAINER_DOMAIN:
            return CONTAINER_DOMAIN[a]
    return "plataforma"


# ---------------------------------------------------------------- hojas
leaf_of = {}      # unit id -> leaf id
leaves = {}       # leaf id -> node
PASS = re.compile(r"^(miu|icu|okcu|kocu|opu|pcu)\d+$")

jsps = defaultdict(list)
for fn in sorted(os.listdir(ROOT)):
    m = re.match(r"^(m?page\d+)(?:[._]|$)", fn)
    if fn.endswith(".jsp") and m:
        jsps[m.group(1)].append(fn)


def add_leaf(lid, name, kind, file, loc, dom, lang="xml"):
    leaves[lid] = {"id": lid, "name": name, "kind": kind, "language": lang, "loc": max(int(loc), 1),
                   "file": file, "_dom": dom}


# páginas y sus unidades de contenido
for uid, u in units.items():
    if u["service"] != "DefaultPage":
        continue
    members = [x for x in u["unitsOnPage"] if x in units]
    loc = u["loc"] + sum(units[x]["loc"] for x in members) + sum(lines(os.path.join(ROOT, j)) for j in jsps.get(uid, []))
    dom = domain_for(uid) if uid in CONTAINER_DOMAIN else domain_for(u["parent"] or "", u["ancestors"])
    add_leaf(uid, f"{uid} · {u['name']}", "screen", u["file"], loc, dom)
    leaves[uid]["jsp"] = jsps.get(uid, [])
    leaf_of[uid] = uid
    for x in members:
        leaf_of.setdefault(x, uid)

# módulos de operación (opm) y grupos de operaciones (opg), job2
groups = defaultdict(list)
for uid, u in units.items():
    if u["service"] == "OperationModule":
        groups[uid].extend(u["opUnits"])
        leaf_of[uid] = uid
    elif u["parent"] and re.match(r"^(opg\d+|opm\d+|job\d+)$", u["parent"]):
        groups[u["parent"]].append(uid)
in_opm = {m for g, ms in groups.items() if g.startswith("opm") for m in ms}
nested_opg = {}
for gid, members in list(groups.items()):
    if gid.startswith("opg") and members and all(m in in_opm for m in members):
        nested_opg[gid] = next(g for g, ms in groups.items() if g.startswith("opm") and members[0] in ms)
        del groups[gid]  # grupo anidado en un opm: forma parte de ese módulo
for gid, members in groups.items():
    members = [m for m in dict.fromkeys(members) if m in units]
    if gid in units:  # opmN tiene su propio descriptor
        file, loc, name = units[gid]["file"], units[gid]["loc"], None
    else:  # opg/job no tienen descriptor propio: se usa la primera unidad de escritura o la primera
        writes = [m for m in members if units[m]["service"] in WRITE_SVCS] or members
        anchor = sorted(writes, key=lambda x: (re.sub(r"\d", "", x), int(re.sub(r"\D", "", x) or 0)))[0]
        file, loc, name = units[anchor]["file"], 0, None
    loc += sum(units[m]["loc"] for m in members)
    anc = next((units[m]["ancestors"] for m in members if units[m]["ancestors"]), "")
    dom = domain_for(gid, anc)
    # nombre: el del miu que instancia el opm, o el del grupo en _model, o el de la unidad principal
    if gid.startswith("opm"):
        name = next((v["name"] for v in units.values() if v["module"] == gid), gid)
    elif gid.startswith("opg"):
        el = next((o for o in model.iter("OperationGroup") if o.get("id") == gid), None)
        name = el.get("name") if el is not None else units[members[0]]["name"]
    else:
        name = "Init Database (Quartz)"
    kind = "job" if gid.startswith("job") else "module"
    add_leaf(gid, f"{gid} · {name}", kind, file, loc, dom)
    for m in members:
        leaf_of[m] = gid

# operaciones sueltas en áreas, site views o módulos híbridos
for uid, u in units.items():
    if uid in leaf_of or u["service"] in ("DefaultLink", "DefaultPage", "OperationModule"):
        continue
    if re.match(r"^(ln|oln|kln)\d+[a-z]?$", uid) or ".link" in uid or PASS.match(uid):
        continue
    if u["parent"] and re.match(r"^(area|sv|hym)\d+$", u["parent"]):
        add_leaf(uid, f"{uid} · {u['name']}", "module", u["file"], u["loc"], domain_for(u["parent"], u["ancestors"]))
        leaf_of[uid] = uid

# scripts Groovy
GROOVY = os.path.join(DESCR, "groovy")
for fn in sorted(os.listdir(GROOVY)):
    if fn.endswith(".groovy"):
        stem = fn[:-7]
        add_leaf("groovy:" + stem, stem + ".groovy", "module", rel(os.path.join(GROOVY, fn)),
                 lines(os.path.join(GROOVY, fn)), GROOVY_DOMAIN.get(stem, "plataforma"), "groovy")

# puntos de entrada de plataforma (web.xml / struts-config.xml)
EP = [
    ("ep:index", "index.jsp (raíz → page14)", "index.jsp", "plataforma"),
    ("ep:login", "Login (/loginAction.do)", "WebRatio_Default.login.jsp", "identidad"),
    ("ep:admin", "Consola WebRatio (/admin.do)", "WEB-INF/administration/WRAdmin.jsp", "plataforma"),
    ("ep:fckeditor", "Conector FCKeditor (/WRResources/CKEditor/filemanager/connectors/*)", "WEB-INF/web.xml", "plataforma"),
    ("ep:debug", "_debug.jsp", "_debug.jsp", "plataforma"),
    ("ep:lucene", "Indexador Lucene (/luceneIndexer)", "_indexer.jsp", "plataforma"),
    ("ep:error", "Página de error", "WebRatio_Default.error.jsp", "plataforma"),
]
for lid, name, f, dom in EP:
    add_leaf(lid, name, "screen", f, lines(os.path.join(ROOT, f)), dom, "jsp")

# almacenes de datos
datastores = {}


def ds(table):
    did = "ds:" + table
    if did not in datastores:
        where = "H2 en memoria de sesión (session_vdb)" if table in session_tables else "Derby (db5)"
        datastores[did] = {"id": did, "name": f"{table} · {where}", "kind": "datastore"}
    return did


for t in sorted(set(class_table.values()) | set(set_table.values())):
    ds(t)
datastores["ds:HTTP_SESSION"] = {"id": "ds:HTTP_SESSION", "name": "Sesión HTTP (UserCtxParam, GroupCtxParam)", "kind": "datastore"}
datastores["ds:application_vdb"] = {"id": "ds:application_vdb", "name": "application_vdb · H2 en memoria (sin entidades)", "kind": "datastore"}
datastores["ds:UPLOAD"] = {"id": "ds:UPLOAD", "name": "upload/ · ficheros subidos (portadas)", "kind": "datastore"}

# ---------------------------------------------------------------- aristas
succ = defaultdict(set)  # unit -> unidades siguientes
for uid, u in units.items():
    if re.match(r"^(ln|oln|kln)\d+[a-z]?$", uid) and u["source"] and u["target"]:
        succ[u["source"]].add(u["target"])
    if u["module"]:
        mod = u["module"]
        if mod in units and units[mod]["inputCollector"]:
            succ[uid].add(units[mod]["inputCollector"])
        else:  # módulo híbrido: entra por su colector y, si no tiene enlaces, a sus páginas/operaciones
            icus = [k for k, v in units.items() if v["parent"] == mod and k.startswith("icu")]
            for k in icus:
                succ[uid].add(k)
            if not any(succ.get(k) for k in icus):
                for k, v in units.items():
                    if v["parent"] == mod and leaf_of.get(k):
                        succ[uid].add(k)
    for lk in u["outLinks"]:
        if lk in units and units[lk]["target"]:
            succ[uid].add(units[lk]["target"])
# páginas: las unidades de contenido enlazan desde su página
for uid, u in units.items():
    if u["service"] == "DefaultPage":
        for x in u["unitsOnPage"]:
            succ[uid] |= succ.get(x, set())

edges = {}


def add_edge(s, t, kind):
    if s != t and s in leaves | datastores and t in leaves | datastores:
        key = (s, t)
        prio = {"write": 4, "read": 3, "dispatch": 2, "call": 1}
        if key not in edges or prio[kind] > prio[edges[key]]:
            edges[key] = kind


unresolved = []
for uid in list(units):
    src_leaf = leaf_of.get(uid)
    if not src_leaf:
        continue
    seen, q = set(), deque((t, False) for t in succ.get(uid, ()))
    while q:
        t, via = q.popleft()
        if (t, via) in seen:
            continue
        seen.add((t, via))
        if t in leaf_of:
            add_edge(src_leaf, leaf_of[t], "dispatch" if via else "call")
        elif t in units and (PASS.match(t) or ".link" in t):
            for n in succ.get(t, ()):
                q.append((n, True))
        elif t not in units:
            unresolved.append((uid, t))

# datos
for uid, u in units.items():
    lf = leaf_of.get(uid)
    if not lf:
        continue
    kind = "write" if u["service"] in WRITE_SVCS else ("read" if u["service"] in READ_SVCS or u["entity"] else None)
    if kind:
        own = {class_table[class_of_entity[e]] for e in u["entity"] if class_of_entity.get(e) in class_table}
        own |= {set_table[role_field[r]] for r in u.get("roles", []) if role_field.get(r) in set_table}
        for t in tables_of(u):  # una unidad de escritura escribe su entidad (o su rol); el resto lo consulta
            add_edge(lf, ds(t), "write" if kind == "write" and t in own else "read")
    if u["service"] == "GetUnit":
        add_edge(lf, "ds:HTTP_SESSION", "read")
    if u["service"] in ("LoginUnit", "LogoutUnit"):
        add_edge(lf, "ds:HTTP_SESSION", "write")
    if u["script"]:
        stem = os.path.basename(u["script"])[:-7]
        add_edge(lf, "groovy:" + stem, "call")
    if kind == "write" and u["service"] in ("CreateUnit", "ModifyUnit") and "ent1" in u["entity"] and 'type="blob"' in u["raw"]:
        add_edge(lf, "ds:UPLOAD", "write")
# vistas SQL derivadas de tablas (structure.sql)
sql = text(os.path.join(DESCR, "sql", "structure.sql")) + re.sub(r'create view "?([A-Z_]+)"?', r'create view "APP"."\1"', text(os.path.join(ROOT, "WEB-INF", "classes", "session_vdb.prepare.sql")))
for m in re.finditer(r'create view "APP"\."([A-Z_]+)"(.*?);', sql, re.S | re.I):
    refs = set(re.findall(r'"APP"\."([A-Z_]+)"', m.group(2))) | set(re.findall(r'\b(?:from|join)\s+([A-Z_]+)\b', m.group(2), re.I))
    for t in {r.upper() for r in refs} - {m.group(1)}:
        if "ds:" + t in datastores and "ds:" + m.group(1) in datastores:
            add_edge("ds:" + m.group(1), "ds:" + t, "read")
# plataforma
add_edge("ep:index", "page14", "dispatch")
add_edge("ep:login", "lgu3", "dispatch") if "lgu3" in leaves else None
add_edge("job2", "groovy:launchSQL", "call")
for t in sorted(set(re.findall(r'create table "APP"\."([A-Z_]+)"', sql, re.I))):
    if "ds:" + t in datastores:
        add_edge("groovy:launchSQL", "ds:" + t, "write")

# ---------------------------------------------------------------- entradas y callejones
entry = [p for p in home_pages + area_defaults if p in leaves]
entry += ["mpage1", "mpage3", "job2"] + [lid for lid, *_ in EP]
entry = list(dict.fromkeys(e for e in entry if e in leaves))
inbound = defaultdict(int)
for (s, t), k in edges.items():
    inbound[t] += 1
pages_no_in = sorted(l for l in leaves if leaves[l]["kind"] == "screen" and not inbound[l] and l not in entry)
dead = sorted(l for l in leaves if not inbound[l] and l not in entry and leaves[l]["kind"] != "screen")
dead += [d for d in datastores if not inbound[d] and not any(s == d for s, _ in edges)]

# ---------------------------------------------------------------- árbol
children = defaultdict(list)
for lid, n in leaves.items():
    c = {k: v for k, v in n.items() if not k.startswith("_") and k != "jsp"}
    if n.get("jsp"):
        c["jsp"] = n["jsp"]
    children[n["_dom"]].append(c)
children["data"] = sorted(datastores.values(), key=lambda d: d["id"])
tree = {"id": "sys", "name": "BookStore", "kind": "system", "children": [
    {"id": "dom:" + d, "name": name, "kind": "domain", "children": sorted(children[d], key=lambda c: c["id"])}
    for d, name in DOMAINS if children[d]]}

# ficheros únicos
files = defaultdict(list)
for n in leaves.values():
    files[n["file"]].append(n["id"])
dups = {f: ids for f, ids in files.items() if len(ids) > 1}

topo = {
    "system": "BookStore",
    "root": tree,
    "edges": [{"source": s, "target": t, "kind": k} for (s, t), k in sorted(edges.items())],
    "entryPoints": entry,
    "deadEnds": dead,
    "observations": [],
    "flows": [],
    "_stats": {"members": {l: sorted(u for u, lf in leaf_of.items() if lf == l and u != l) for l in leaves}, "nestedOperationGroups": nested_opg, "pagesWithoutInbound": pages_no_in, "unresolvedTargets": sorted(set(t for _, t in unresolved)),
               "duplicateFiles": dups},
}
# ---------------------------------------------------------------- observaciones y flujos
def count(target, kind):
    return sum(1 for (s_, t_), k in edges.items() if t_ == target and k == kind)


miu_count = sum(1 for k in units if k.startswith("miu"))
topo["observations"] = [
    f"BOOK es el almacén más acoplado: {count('ds:BOOK', 'write')} hojas escriben en él y {count('ds:BOOK', 'read')} lo leen. "
    "Lo escriben Administración (dlu1, mfu25, opm2, opm11), la valoración pública (opm1) y la carga inicial. EDITORIAL_REVIEW "
    "se escribe desde Administración (opg3) y desde las reseñas que también se ven en la parte pública (opg9, dlu17). "
    "El módulo Catálogo del destino debe ser el único dueño de estas tablas.",
    "El carrito vive en otra base (session_vdb, H2 en memoria por sesión). Su única dependencia de Catálogo es leer BOOK y "
    "BOOK_PRICE_VIEW al añadir (opm14). Es un buen candidato a extraer, pero opg6 (Save Order) cruza la frontera: escribe "
    "ORDER y ORDER_ITEM en Derby y borra CART y CART_ITEM en H2 en el mismo grupo de operaciones.",
    f"La navegación se despacha por configuración: {miu_count} instancias de módulo (miu) y los colectores de entrada y "
    "salida enlazan páginas con módulos. Todos los destinos se han resuelto contra los descriptores (ninguno sin resolver). "
    "Además, struts-config.xml expone acciones genéricas page_*/form_*, así que toda página es alcanzable por URL y "
    "ninguna se da por muerta aunque no tenga enlaces entrantes.",
    f"{len(nested_opg)} grupos de operaciones están anidados dentro de un módulo de operación y se han fusionado con él "
    "(" + ", ".join(f"{g}→{m}" for g, m in sorted(nested_opg.items())) + ").",
    "Candidatos a código muerto: computeover18.groovy, concatenateauthors.groovy y generateauthors.groovy (ningún "
    "descriptor los cita) y la base application_vdb (declarada, sin entidades).",
    "Fuera del modelo de negocio hay puntos de entrada técnicos sin ningún flujo: la consola /admin.do, el conector "
    "FCKeditor, _debug.jsp y /luceneIndexer. Coinciden con hallazgos de seguridad de ASSESSMENT.md y no se migran.",
]
topo["flows"] = [
    {"name": "Explorar el catálogo y consultar un libro", "persona": "Visitante de la tienda",
     "description": "Una persona entra en la tienda, recorre las categorías y abre la ficha de un libro con su precio, autores y reseñas.",
     "steps": [
         {"label": "Entra en la página de inicio", "nodes": ["ep:index", "page14"]},
         {"label": "Ve categorías y libros destacados", "nodes": ["page14", "ds:CATEGORY", "ds:BOOK"]},
         {"label": "Abre una categoría y sus relacionadas", "nodes": ["page16", "ds:CATEGORY_RELATED_CATEGORY"]},
         {"label": "Consulta la ficha con precio de venta", "nodes": ["page21", "ds:BOOK_PRICE_VIEW", "ds:BOOK_AUTHOR"]},
         {"label": "Lee las reseñas editoriales", "nodes": ["page69", "ds:EDITORIAL_REVIEW"]},
         {"label": "Ve la página del autor", "nodes": ["page66", "ds:AUTHOR"]},
     ]},
    {"name": "Llenar el carrito y ajustar cantidades", "persona": "Cliente con sesión iniciada",
     "description": "Una clienta inicia sesión, añade libros al carrito y cambia las cantidades antes de comprar.",
     "steps": [
         {"label": "Inicia sesión desde la cabecera", "nodes": ["mpage3", "lgu3", "ds:HTTP_SESSION"]},
         {"label": "Pulsa Comprar en la ficha del libro", "nodes": ["page21", "page4"]},
         {"label": "Añade el libro con el precio del momento", "nodes": ["opm14", "ds:BOOK_PRICE_VIEW", "ds:CART_ITEM"]},
         {"label": "Revisa el carrito con importes y total", "nodes": ["page2", "ds:CART_ITEM_PARTIAL_AMOUNT_VIEW", "ds:CART_TOTAL_AMOUNT_VIEW"]},
         {"label": "Suma o resta unidades (a cero se borra la línea)", "nodes": ["opm13", "groovy:addORremovefromcart", "ds:CART_ITEM"]},
     ]},
    {"name": "Confirmar el pedido y descargar el resumen", "persona": "Cliente con sesión iniciada",
     "description": "Un cliente confirma el carrito, el sistema crea el pedido, vacía el carrito y ofrece el resumen en PDF.",
     "steps": [
         {"label": "Confirma el carrito", "nodes": ["page2", "opg6"]},
         {"label": "Se crea el pedido con sus líneas", "nodes": ["opg6", "ds:ORDER", "ds:ORDER_ITEM"]},
         {"label": "Se vacía el carrito", "nodes": ["opg6", "ds:CART", "ds:CART_ITEM"]},
         {"label": "Ve la confirmación del pedido", "nodes": ["page2", "ds:ORDER_TOTAL_AMOUNT_VIEW"]},
         {"label": "Descarga el resumen del pedido", "nodes": ["page72", "ds:ORDER_ITEM"]},
     ]},
    {"name": "Mantener libros y categorías", "persona": "Administradora de la tienda",
     "description": "La administradora da de alta o edita un libro con su precio y descuento y organiza las categorías.",
     "steps": [
         {"label": "Entra en la gestión de libros", "nodes": ["mpage1", "page43"]},
         {"label": "Guarda el libro, sus autores y su portada", "nodes": ["opm2", "ds:BOOK", "ds:BOOK_AUTHOR", "ds:UPLOAD"]},
         {"label": "Calcula el ahorro del precio", "nodes": ["opm5"]},
         {"label": "Organiza las categorías", "nodes": ["page5", "opm3", "ds:CATEGORY"]},
         {"label": "Revisa los pedidos recibidos", "nodes": ["page42", "page65", "ds:ORDER"]},
     ]},
]
missing = sorted({n for f in topo["flows"] for st in f["steps"] for n in st["nodes"]} - set(leaves) - set(datastores))
assert not missing, f"nodos de flujo inexistentes: {missing}"

os.makedirs(os.path.dirname(OUT), exist_ok=True)
with open(OUT, "w", encoding="utf-8") as f:
    json.dump(topo, f, ensure_ascii=False, indent=1)

# ---------------------------------------------------------------- resumen
kinds = defaultdict(int)
for e in topo["edges"]:
    kinds[e["kind"]] += 1
print(f"Descriptores leídos: {len(units)} · hojas: {len(leaves)} · almacenes: {len(datastores)}")
for d, name in DOMAINS:
    ch = children[d]
    print(f"  {name:32} {len(ch):3} hojas · {sum(c.get('loc', 0) for c in ch):6} líneas")
print("Aristas:", dict(kinds), "total", len(topo["edges"]))
print("Entradas:", ", ".join(entry))
print("Callejones (sin entrada):", ", ".join(dead) or "ninguno")
print("Páginas sin enlace entrante (alcanzables por URL page_*.do, no se dan por muertas):", ", ".join(pages_no_in) or "ninguna")
print("Destinos de enlace sin descriptor:", ", ".join(topo["_stats"]["unresolvedTargets"]) or "ninguno")
print("Ficheros repetidos entre hojas:", dups or "ninguno")
