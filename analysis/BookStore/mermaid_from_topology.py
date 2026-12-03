#!/usr/bin/env python3
"""Genera call-graph.mmd, data-lineage.mmd y critical-path.mmd a partir de analysis/BookStore/topology.json.

Uso: python3 -I analysis/BookStore/mermaid_from_topology.py
Los grafos se agregan a nivel de dominio (y de tabla en el linaje) para quedar por debajo de ~40 aristas.
"""
import json
import os
from collections import defaultdict

BASE = os.path.join("analysis", "BookStore")
t = json.load(open(os.path.join(BASE, "topology.json"), encoding="utf-8"))

dom_of, name_of, dom_name = {}, {}, {}
for d in t["root"]["children"]:
    dom_name[d["id"]] = d["name"]
    for c in d["children"]:
        dom_of[c["id"]] = d["id"]
        name_of[c["id"]] = c["name"]


def nid(x):
    return x.replace("dom:", "").replace("ds:", "ds_").replace(":", "_").replace("-", "_")


def esc(s):
    return s.replace('"', "'")


# ------------------------------------------------------------ call-graph (dominios)
calls = defaultdict(set)
for e in t["edges"]:
    if e["kind"] in ("call", "dispatch"):
        a, b = dom_of[e["source"]], dom_of[e["target"]]
        if a != b:
            calls[(a, b)].add(e["kind"])
entry_doms = defaultdict(list)
for ep in t["entryPoints"]:
    entry_doms[dom_of[ep]].append(ep)
L = ["%% Grafo de llamadas por dominio (modernize-map). Flecha continua: enlace directo; discontinua: despacho por",
     "%% instancia de módulo. Los dominios con puntos de entrada van resaltados y los enumeran.",
     "graph TD"]
for d, name in dom_name.items():
    if d == "dom:data":
        continue
    eps = entry_doms.get(d)
    label = esc(name) + ("<br/>entradas: " + ", ".join(e.replace("ep:", "") for e in eps) if eps else "")
    L.append(f'  {nid(d)}["{label}"]')
for (a, b), kinds in sorted(calls.items()):
    arrow = "-->" if "call" in kinds else "-.->"
    L.append(f"  {nid(a)} {arrow} {nid(b)}")
L.append("  classDef entrada fill:#cc785c,stroke:#8a4a33,color:#fff")
L.append("  class " + ",".join(nid(d) for d in entry_doms) + " entrada")
open(os.path.join(BASE, "call-graph.mmd"), "w", encoding="utf-8").write("\n".join(L) + "\n")
n_calls = len(calls)

# ------------------------------------------------------------ data-lineage (dominio → tabla)
lin = defaultdict(set)
for e in t["edges"]:
    if e["kind"] in ("read", "write") and e["target"].startswith("ds:") and not e["source"].startswith("ds:"):
        lin[(dom_of[e["source"]], e["target"])].add(e["kind"])
# solo tablas base (las vistas se derivan de ellas) para no pasar de ~40 aristas
# y sin la carga inicial (launchSQL escribe todas las tablas de db5): se resume en un comentario
lin = {k: v for k, v in lin.items() if not k[1].endswith("_VIEW") and k[0] != "dom:inicializacion"}
L = ["%% Linaje de datos: qué dominio lee (discontinua) o escribe (continua, «w») cada tabla. Las vistas *_VIEW",
     "%% se omiten: se derivan de sus tablas base. La carga inicial (job2 → launchSQL.groovy) escribe todas las tablas",
     "%% de db5 y tampoco se dibuja. Detalle completo en topology.json.",
     "graph LR"]
used_ds = sorted({k[1] for k in lin})
for d in sorted({k[0] for k in lin}):
    L.append(f'  {nid(d)}["{esc(dom_name[d])}"]')
for ds in used_ds:
    L.append(f'  {nid(ds)}[("{esc(name_of[ds])}")]')
for (d, ds), kinds in sorted(lin.items()):
    L.append(f"  {nid(d)} -->|w| {nid(ds)}" if "write" in kinds else f"  {nid(d)} -.-> {nid(ds)}")
open(os.path.join(BASE, "data-lineage.mmd"), "w", encoding="utf-8").write("\n".join(L) + "\n")
n_lin = len(lin)

# ------------------------------------------------------------ critical-path (flujo principal: carrito y pedido)
L = ["%% Camino crítico: un cliente añade un libro, ajusta cantidades y confirma el pedido.",
     "%% Sin tiempos p50/p99: assess no encontró telemetría.",
     "flowchart TD"]
steps = []
for f in t["flows"]:
    if f["name"].startswith(("Llenar el carrito", "Confirmar el pedido")):
        steps += f["steps"]
prev = None
for i, st in enumerate(steps):
    sid = f"s{i}"
    nodes = ", ".join(name_of.get(n, n) for n in st["nodes"])
    L.append(f'  {sid}["{esc(st["label"])}<br/><small>{esc(nodes)}</small>"]')
    if prev:
        L.append(f"  {prev} --> {sid}")
    prev = sid
open(os.path.join(BASE, "critical-path.mmd"), "w", encoding="utf-8").write("\n".join(L) + "\n")
print(f"call-graph.mmd: {n_calls} aristas · data-lineage.mmd: {n_lin} aristas · critical-path.mmd: {len(steps)} pasos")
