-- 002 · Ficha de libro: texto legible en descripciones, comentarios y reseñas (Cambio intencionado).
-- La semilla del legacy (data.sql) guarda los saltos de línea como el texto «\n» y algunos caracteres
-- como códigos «\XX», y el legacy los muestra tal cual. Aquí se convierten:
--   \n → salto de línea;
--   Windows-1252: \92 ’  \93 “  \94 ”  \95 •  \96 –  \97 —;
--   Latin-1: \BD ½  \E9 é  \F2 ò  \FA ú;   Mac Roman: \87 á  \D5 ’ («Vel\87squez\D5s» → «Velásquez’s»);
--   y se quitan los saltos de línea y espacios sobrantes al final.
-- Solo afecta a libro.descripcion, comentario.texto y resena_editorial.texto (141 filas en la semilla);
-- ningún título, autor ni categoría lleva estos códigos. Rango de 002: V10–V19.

create function pg_temp.legible(t text) returns text language sql immutable as $$
    select rtrim(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(replace(
        t,
        '\n', chr(10)),
        '\92', '’'), '\93', '“'), '\94', '”'), '\95', '•'), '\96', '–'), '\97', '—'),
        '\BD', '½'), '\E9', 'é'), '\F2', 'ò'), '\FA', 'ú'),
        '\87', 'á'), '\D5', '’'), chr(10) || ' ')
$$;

update libro set descripcion = pg_temp.legible(descripcion) where descripcion ~ '\\(n|[0-9A-F]{2})';
update comentario set texto = pg_temp.legible(texto) where texto ~ '\\(n|[0-9A-F]{2})';
update resena_editorial set texto = pg_temp.legible(texto) where texto ~ '\\(n|[0-9A-F]{2})';
