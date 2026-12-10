package bookstore.catalogo.api;

import java.util.List;

/**
 * Un libro en un listado (FR-005). {@code precioVenta} es una cadena con dos decimales calculada en el
 * servidor (RULE-001, D06); {@code moneda} es siempre «EUR».
 */
public record LibroResumen(
        long id, String titulo, List<Referencia> autores, String precioVenta, String moneda, String miniatura) {}
