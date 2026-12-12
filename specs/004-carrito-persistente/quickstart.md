# Quickstart: validar 004 contra la pila

Guía para comprobar a mano las tres historias contra una pila desechable. No se usa el puerto ni la
base de datos de ninguna otra pila.

## 1. Arranque

```sh
cp .env.example /tmp/bs-ana.env   # POSTGRES_PASSWORD propia; PUERTO_WEB=18040
docker compose -p bs-ana --env-file /tmp/bs-ana.env up -d --build --wait
```

Las cuentas de prueba (`cliente1`–`cliente9`) se crean al arrancar, con la contraseña de
`CUENTAS_PRUEBA_CONTRASENA` (R4).

## 2. Historia 1 · el carrito del visitante sigue ahí

1. En `http://localhost:18040/libros/1`, añadir 2 unidades.
2. Comprobar que la cookie `CARRITO` tiene caducidad de 30 días (herramientas del navegador) y que
   `SESION` no existe.
3. Cerrar el navegador entero y volver a abrir `/carrito`: libro 1 × 2, 53,34 €.
4. Caducidad: en la base de datos,
   `update carrito set actualizado_en = now() - interval '31 days' where usuario_id is null;`
   Al recargar `/carrito`, el carrito está vacío y no aparece «Mi carrito».

## 3. Historia 2 · iniciar sesión y combinar

1. Como visitante, añadir el libro 2 × 1.
2. «Iniciar sesión» con `cliente7` y una contraseña incorrecta: «Usuario o contraseña incorrectos»;
   el carrito sigue con el libro 2.
3. Con la contraseña correcta: vuelve a la página de antes, la cabecera dice «Hola, cliente7» y el
   carrito de la cuenta tiene el libro 2.
4. En otro navegador (o una ventana privada), añadir el libro 1 × 2 como visitante e iniciar sesión
   con `cliente7`: el carrito tiene el libro 2 × 1 y el libro 1 × 2, 116,42 €.
5. Volver al primer navegador y recargar `/carrito`: el mismo carrito.

## 4. Historia 3 · cerrar sesión

1. «Cerrar sesión»: no aparece «Mi carrito» ni «Hola, cliente7».
2. Volver a iniciar sesión: el carrito sigue con 116,42 €.
3. Inactividad: con la sesión iniciada,
   `update sesion set ultimo_uso = now() - interval '31 minutes';`
   Al recargar, el navegador es un visitante.

## 5. API (curl)

```sh
U=http://localhost:18040/api
curl -s -c j -b j $U/sesion                                   # {"usuario":null} y XSRF-TOKEN
X=$(awk '/XSRF-TOKEN/{print $7}' j)
curl -s -c j -b j -H "X-XSRF-TOKEN: $X" -H 'Content-Type: application/json' \
     -d '{"usuario":"cliente7","contrasena":"…"}' $U/sesion   # usuario, carrito y avisos
curl -s -b j $U/carrito                                       # carrito de la cuenta
curl -s -c j -b j -H "X-XSRF-TOKEN: $X" -X DELETE $U/sesion -o /dev/null -w '%{http_code}\n'   # 204
```

## 6. Limpieza

```sh
docker compose -p bs-ana down -v
```
