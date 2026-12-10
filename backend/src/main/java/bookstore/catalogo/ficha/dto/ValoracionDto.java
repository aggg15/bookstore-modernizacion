package bookstore.catalogo.ficha.dto;

/** Media con un decimal («4.5») o {@code null} sin votos, y número de votos (RULE-006). */
public record ValoracionDto(String media, long votos) {}
