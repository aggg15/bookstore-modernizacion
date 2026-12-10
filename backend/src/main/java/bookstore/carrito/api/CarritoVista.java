package bookstore.carrito.api;

import java.util.List;

/**
 * El carrito según contracts/carrito.openapi.yaml: líneas en orden de alta, unidades, total en euros
 * con dos decimales y los límites, para que la interfaz no los repita (FR-003, FR-016).
 */
public record CarritoVista(List<LineaVista> lineas, int unidades, String total, String moneda, Limites limites) {

    public record Limites(int cantidadMaxima, int lineasMaximas) {}
}
