package bookstore.carrito.api;

/** Una línea del carrito según el contrato. Importes como cadenas con dos decimales (D06). */
public record LineaVista(
        long id, long libroId, String titulo, String miniatura, String importeUnitario, int cantidad,
        String importeLinea) {}
