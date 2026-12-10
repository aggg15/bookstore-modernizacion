package bookstore.catalogo.precio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraPreciosTest {

    private final CalculadoraPrecios calculadora = new CalculadoraPrecios();

    @ParameterizedTest(name = "{0} con {1} % → {2}")
    @DisplayName("RULE-001 precio de venta con 2 decimales HALF_UP (D06)")
    @CsvSource({
        "30.00, 11.10, 26.67",   // libro 1
        "145.00, 56.50, 63.08",  // 63.075
        "70.35, 21.60, 55.15",   // 55.1544
        "29.88, 15.60, 25.22",   // libro 22
        "19.99, 0, 19.99"        // sin descuento
    })
    void precioDeVenta(String lista, String descuento, String esperado) {
        BigDecimal precio = calculadora.precioVenta(new BigDecimal(lista), new BigDecimal(descuento));
        assertThat(precio).isEqualByComparingTo(esperado);
        assertThat(precio.scale()).isEqualTo(CalculadoraPrecios.ESCALA);
    }

    // 002 (T006): ahorro y casos de la ficha.

    @ParameterizedTest(name = "{0} con {1} % → venta {2}, ahorro {3}")
    @DisplayName("RULE-002 el ahorro es precio de lista menos precio de venta, con 2 decimales")
    @CsvSource({
        "30.00, 11.10, 26.67, 3.33",   // libro 1
        "145.00, 56.50, 63.08, 81.92", // libro 2: 63.075 → 63.08
        "70.35, 21.60, 55.15, 15.20",  // 55.1544
        "19.99, 0, 19.99, 0.00"        // sin descuento
    })
    void ahorro(String lista, String descuento, String venta, String ahorro) {
        BigDecimal resultado = calculadora.ahorro(new BigDecimal(lista), new BigDecimal(descuento));
        assertThat(resultado).isEqualByComparingTo(ahorro);
        assertThat(resultado.scale()).isEqualTo(CalculadoraPrecios.ESCALA);
        assertThat(new BigDecimal(lista).subtract(resultado))
                .isEqualByComparingTo(calculadora.precioVenta(new BigDecimal(lista), new BigDecimal(descuento)))
                .isEqualByComparingTo(venta);
    }

    @Test
    @DisplayName("RULE-001 descuento vacío = 0 %: precio de venta igual al de lista y ahorro 0.00")
    void descuentoNulo() {
        assertThat(calculadora.precioVenta(new BigDecimal("30"), null)).isEqualByComparingTo("30.00");
        assertThat(calculadora.precioVenta(new BigDecimal("30"), null).scale()).isEqualTo(2);
        assertThat(calculadora.ahorro(new BigDecimal("30"), null)).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("RULE-026 los importes salen como cadenas con exactamente 2 decimales")
    void cadenasConDosDecimales() {
        assertThat(calculadora.precioVenta(new BigDecimal("30"), new BigDecimal("11.1")).toPlainString()).isEqualTo("26.67");
        assertThat(calculadora.ahorro(new BigDecimal("30"), new BigDecimal("11.1")).toPlainString()).isEqualTo("3.33");
        assertThat(calculadora.ahorro(new BigDecimal("19.99"), BigDecimal.ZERO).toPlainString()).isEqualTo("0.00");
    }
}
