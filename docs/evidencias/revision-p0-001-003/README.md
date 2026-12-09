# Revisión de las reglas P0 de 001 y 003 contra el legacy en ejecución

Evidencia de `docs/memoria.md` §2.3 («Reglas P0 de 001 y 003»). Cliente HTTP en Python (solo biblioteca
estándar) que recorre el legacy como lo haría un navegador. Envía los formularios con su token CSRF y con
las cabeceras `Origin` y `Referer`, que el runtime de WebRatio exige.

| Fichero | Qué comprueba | ¿Modifica datos? |
|---|---|---|
| `wr.py` | Cliente: sesión, formularios, inicio de sesión. Lee las cuentas de demostración de `data.sql` al ejecutar y no las imprime. | — |
| `carrito.py` | RULE-004, RULE-005, RULE-009, RULE-020 (líneas nuevas) y RULE-021 | Solo crea carritos (H2 en memoria) |
| `cruzada.py` | RULE-001, RULE-010, RULE-022 y RULE-026 (comprobación cruzada de 002 y 004) | Solo crea carritos |
| `catalogo.py` | RULE-017, RULE-016, RULE-025 y RULE-020 (precio congelado) | **Sí**: crea un ciclo de categorías, borra las categorías 7, 9 y 10 y cambia el descuento del libro 6 |
| `salida.txt` | Salida completa de una ejecución sobre una base recién creada | — |

## Cómo reproducirlo

`catalogo.py` borra datos, así que **no se ejecuta contra la instancia de `http://localhost:8088`**, sino
contra una desechable. Hay que levantarla desde una copia aparte del legacy, para no escribir en
`legacy/BookStore`:

```bash
cp -a legacy/BookStore /tmp/bookstore-prueba
sed -i.bak 's/127.0.0.1:8088:8080/127.0.0.1:8089:8080/' /tmp/bookstore-prueba/compose.yaml
(cd /tmp/bookstore-prueba && docker compose -p bookstore-prueba up -d --build)

cd docs/evidencias/revision-p0-001-003
python3 -I carrito.py && python3 -I cruzada.py && python3 -I catalogo.py   # en este orden

(cd /tmp/bookstore-prueba && docker compose -p bookstore-prueba down -v --rmi local) && rm -rf /tmp/bookstore-prueba
```

`BASE` cambia la URL (por defecto `http://localhost:8089`). Los OID de las líneas y los carritos cambian
de una ejecución a otra; los importes y los veredictos no.
