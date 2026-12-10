package bookstore.catalogo.precio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/**
 * Precio de venta de un libro (RULE-001, D06, research.md R3). Es el único sitio donde se calcula:
 * la interfaz lo recibe ya calculado (constitución IV). 002 la amplía con el ahorro.
 */
@Component
public class CalculadoraPrecios {

    /** Euros con céntimos (D06). */
    public static final int ESCALA = 2;

    /** Redondeo comercial al céntimo (D06): 63.075 → 63.08. */
    public static final RoundingMode REDONDEO = RoundingMode.HALF_UP;

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    /** {@code precioLista − precioLista × descuento / 100}, redondeado a {@link #ESCALA} con {@link #REDONDEO}. */
    public BigDecimal precioVenta(BigDecimal precioLista, BigDecimal descuento) {
        BigDecimal rebaja = precioLista.multiply(descuento).divide(CIEN);
        return precioLista.subtract(rebaja).setScale(ESCALA, REDONDEO);
    }
}
