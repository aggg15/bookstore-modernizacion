package bookstore.carrito;

import bookstore.catalogo.precio.CalculadoraPrecios;
import java.math.BigDecimal;
import java.util.List;

/**
 * Importes del carrito (RULE-004, RULE-005, RULE-026; research.md R5). Es el único sitio donde se
 * calculan: la línea y el total no se guardan, así que el total siempre es la suma de lo mostrado
 * (FR-007). El importe unitario ya llega redondeado a dos decimales (D06), así que multiplicar por
 * una cantidad entera y sumar es exacto.
 */
public final class CalculadoraImportesCarrito {

    /** Importe unitario y cantidad de una línea. */
    public record Linea(BigDecimal importeUnitario, int cantidad) {}

    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(CalculadoraPrecios.ESCALA);

    private CalculadoraImportesCarrito() {}

    /** {@code importeUnitario × cantidad}, con escala 2 (RULE-004). */
    public static BigDecimal importeLinea(BigDecimal importeUnitario, int cantidad) {
        return importeUnitario.multiply(BigDecimal.valueOf(cantidad))
                .setScale(CalculadoraPrecios.ESCALA, CalculadoraPrecios.REDONDEO);
    }

    /** Suma de los importes de línea; {@code 0.00} sin líneas (RULE-005). */
    public static BigDecimal total(List<Linea> lineas) {
        return lineas.stream()
                .map(l -> importeLinea(l.importeUnitario(), l.cantidad()))
                .reduce(CERO, BigDecimal::add);
    }

    /** Suma de las cantidades (FR-017). */
    public static int unidades(List<Linea> lineas) {
        return lineas.stream().mapToInt(Linea::cantidad).sum();
    }
}
