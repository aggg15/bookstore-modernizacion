package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThat;

import bookstore.carrito.CalculadoraImportesCarrito.Linea;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * SC-001: el total coincide siempre con la suma exacta de lo que se muestra en cada línea. El oráculo
 * cuenta en céntimos enteros, de forma independiente de {@link CalculadoraImportesCarrito}.
 */
class ImportesPropiedadesTest {

    /** Precio de venta, en céntimos, de los libros 1–60 de la migración V2 (D06: HALF_UP a 2 decimales). */
    private static final long[] CENTIMOS = {
        2667, 6308, 6610, 1169, 2835, 2435, 1970, 1162, 3881, 3227, 5515, 5324, 1263, 1695, 1276, 1509,
        2852, 8361, 2425, 2433, 6792, 2522, 944, 3306, 1766, 6228, 2915, 2271, 5502, 1195, 1555, 6584,
        7827, 3552, 5520, 1198, 952, 737, 1324, 1515, 755, 1286, 1045, 1779, 1874, 1355, 1556, 1369,
        1511, 824, 2553, 2483, 3096, 2302, 2800, 6141, 2247, 1273, 2412, 993};

    @Test
    @DisplayName("SC-001 en 100 carritos al azar el total es la suma exacta de las líneas")
    void totalEsLaSumaExactaEnCienCarritos() {
        Random azar = new Random(20261210L);
        for (int carrito = 0; carrito < 100; carrito++) {
            int numLineas = 1 + azar.nextInt(50);
            List<Linea> lineas = new ArrayList<>();
            long esperadoCentimos = 0;
            int unidades = 0;
            for (int i = 0; i < numLineas; i++) {
                long precio = CENTIMOS[azar.nextInt(CENTIMOS.length)];
                int cantidad = 1 + azar.nextInt(99);
                lineas.add(new Linea(BigDecimal.valueOf(precio, 2), cantidad));
                BigDecimal mostrado = CalculadoraImportesCarrito.importeLinea(BigDecimal.valueOf(precio, 2), cantidad);
                assertThat(mostrado).isEqualTo(BigDecimal.valueOf(precio * cantidad, 2));
                esperadoCentimos += precio * cantidad;
                unidades += cantidad;
            }
            assertThat(CalculadoraImportesCarrito.total(lineas))
                    .as("carrito %d", carrito)
                    .isEqualTo(BigDecimal.valueOf(esperadoCentimos, 2));
            assertThat(CalculadoraImportesCarrito.unidades(lineas)).isEqualTo(unidades);
        }
    }
}
