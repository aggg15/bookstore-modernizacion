package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThat;

import bookstore.carrito.CalculadoraImportesCarrito.Linea;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Importes del carrito con los ejemplos de la US1 (research.md R5, D06). */
class CalculadoraImportesCarritoTest {

    private static Linea linea(String unitario, int cantidad) {
        return new Linea(new BigDecimal(unitario), cantidad);
    }

    @Test
    @DisplayName("RULE-004 importe de línea = importe unitario × cantidad")
    void importeDeLinea() {
        assertThat(CalculadoraImportesCarrito.importeLinea(new BigDecimal("26.67"), 2)).isEqualTo("53.34");
        // D06, Cambio intencionado: el legacy mostraba 110.31 (2 × 55.1544); ahora 2 × 55.15.
        assertThat(CalculadoraImportesCarrito.importeLinea(new BigDecimal("55.15"), 2)).isEqualTo("110.30");
    }

    @Test
    @DisplayName("RULE-005 total = suma de las líneas; vacío = 0.00")
    void totalEsLaSumaDeLasLineas() {
        assertThat(CalculadoraImportesCarrito.total(List.of(linea("26.67", 2), linea("63.08", 1))))
                .isEqualTo("116.42");
        assertThat(CalculadoraImportesCarrito.total(List.of())).isEqualTo("0.00");
    }

    @Test
    @DisplayName("RULE-026 importes con escala 2")
    void importesConEscalaDos() {
        assertThat(CalculadoraImportesCarrito.importeLinea(new BigDecimal("10"), 3).scale()).isEqualTo(2);
        assertThat(CalculadoraImportesCarrito.total(List.of(linea("10", 1))).scale()).isEqualTo(2);
        assertThat(CalculadoraImportesCarrito.total(List.of()).scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("FR-017 unidades = suma de las cantidades")
    void unidadesSonLaSumaDeLasCantidades() {
        assertThat(CalculadoraImportesCarrito.unidades(List.of(linea("26.67", 2), linea("63.08", 1)))).isEqualTo(3);
        assertThat(CalculadoraImportesCarrito.unidades(List.of())).isZero();
    }
}
