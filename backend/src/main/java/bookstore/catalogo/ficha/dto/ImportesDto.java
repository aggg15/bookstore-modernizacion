package bookstore.catalogo.ficha.dto;

/** Importes de la ficha como cadenas con dos decimales, calculados en el servidor (RULE-001, RULE-002, D06). */
public record ImportesDto(String precioLista, String descuento, String precioVenta, String ahorro, String moneda) {}
