package bookstore.catalogo.ficha.dto;

import java.time.Instant;

/** Reseña editorial, de solo lectura (RULE-018, RULE-023). */
public record ResenaDto(long id, String revisor, String texto, Instant creadaEn) {}
