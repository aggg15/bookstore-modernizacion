-- 002 · Ficha de libro: valoraciones y autor de los comentarios (data-model.md, research R5).
-- Rango de 002: V10–V19. Una migración integrada no se modifica: las correcciones van en V11 y siguientes.

-- RULE-006 y RULE-011: un voto de 1 a 5 por usuario y libro. usuario_id es el de la identidad mínima
-- de 004, sin FK para no acoplar los módulos (R5).
create table valoracion (
    libro_id        bigint not null references libro (id),
    usuario_id      bigint not null,
    valor           smallint not null check (valor between 1 and 5),
    actualizada_en  timestamptz not null default now(),
    primary key (libro_id, usuario_id)
);

-- RULE-012 (Cambio intencionado): se guarda quién comenta. Nulo en los 88 comentarios migrados,
-- porque el legacy no lo registraba. Sin FK por el mismo motivo (R5).
alter table comentario add column autor_id bigint null;

-- RULE-012: el texto de un comentario tiene entre 1 y 10.000 caracteres (también los migrados).
alter table comentario add constraint comentario_texto_longitud
    check (char_length(texto) between 1 and 10000);
