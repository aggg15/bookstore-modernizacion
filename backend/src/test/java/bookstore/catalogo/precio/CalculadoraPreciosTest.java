package bookstore.catalogo.precio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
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
}
