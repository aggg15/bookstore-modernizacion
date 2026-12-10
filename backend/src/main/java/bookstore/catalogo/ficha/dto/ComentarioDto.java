package bookstore.catalogo.ficha.dto;

import java.time.Instant;

/** Comentario de un lector (RULE-012). El autor no se publica. */
public record ComentarioDto(long id, String texto, Instant creadoEn) {}
