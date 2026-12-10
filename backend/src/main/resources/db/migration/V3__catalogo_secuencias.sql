-- 001 · Catálogo: las identidades continúan tras el mayor id migrado (V2 inserta los OID del legacy).
select setval(pg_get_serial_sequence('categoria', 'id'), (select max(id) from categoria));
select setval(pg_get_serial_sequence('libro', 'id'), (select max(id) from libro));
select setval(pg_get_serial_sequence('autor', 'id'), (select max(id) from autor));
select setval(pg_get_serial_sequence('comentario', 'id'), (select max(id) from comentario));
select setval(pg_get_serial_sequence('resena_editorial', 'id'), (select max(id) from resena_editorial));
