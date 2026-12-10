# Guía rápida de validación: Catálogo · Ficha de libro

Requisitos: el entorno de 001 levantado (`docker compose up -d`, ver `README.md`) con la migración del
catálogo aplicada, y para la historia 3 un usuario de prueba de 004.

## 1. Pruebas automáticas

```sh
cd backend && ./mvnw verify          # JUnit + Testcontainers: RULE-001, 002, 006, 010, 011, 012, 013, 014, 018, 026
cd frontend && npm test              # formato es-ES (RULE-026)
cd frontend && npx playwright test e2e/ficha-libro.spec.ts   # ficha, axe y 375/768/1280 px
```

Guardar la salida real en `docs/evidencias/002-pruebas.txt`.

## 2. Comprobación manual contra el legacy

| Paso | Nuevo (`/libros/{id}`) | Legacy (`http://localhost:8088`, ficha del mismo libro) |
|---|---|---|
| Libro 1 | 30,00 € · 11,1 % · **26,67 €** · ahorro 3,33 € | € 30.00 · € 11.10 · € 26.67 (sin ahorro) |
| Libro 2 | 145,00 € · 56,5 % · **63,08 €** · ahorro 81,92 € | € 145.00 · € 56.50 · € 63.08 |
| Libro 11 | 70,35 € · 21,6 % · **55,15 €** · ahorro 15,20 € | € 70.35 · € 21.60 · € 55.15 |
| ISBN del libro 1 | `1592531938` (10 caracteres) | `1592531938 ` (11, espacio final) |
| Comentarios del libro 11 | 4, del más antiguo al más reciente | 4 |

## 3. Permisos (API)

```sh
# Sin sesión: 401 y no se guarda nada (RULE-010)
curl -i -X POST localhost/api/catalogo/libros/4/comentarios -H 'Content-Type: application/json' -d '{"texto":"x"}'
curl -i -X PUT  localhost/api/catalogo/libros/4/valoracion  -H 'Content-Type: application/json' -d '{"valor":5}'
# Reseñas: nunca 2xx (RULE-018)
curl -i -X DELETE localhost/api/catalogo/libros/1/resenas/1
```

## 4. Accesibilidad

Recorrer la ficha solo con teclado (tabulador hasta el formulario de comentario, foco visible) y
revisar con un lector de pantalla el texto alternativo de la portada y el anuncio de errores del
formulario.
