package bookstore.carrito;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** US2: cambiar cantidades y quitar artículos (FR-010 a FR-012, RULE-021). */
class CantidadesIT extends ApiCarritoIT {

    @Test
    @DisplayName("RULE-021 «+» suma 1 y «−» resta 1 a la cantidad guardada")
    void masYMenos() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 3);
        long linea = linea(yo, 1);
        incrementar(yo, linea).andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas[0].cantidad").value(4))
                .andExpect(jsonPath("$.lineas[0].importeLinea").value("106.68"))
                .andExpect(jsonPath("$.total").value("106.68"));
        decrementar(yo, linea).andExpect(jsonPath("$.lineas[0].cantidad").value(3));
        decrementar(yo, linea).andExpect(jsonPath("$.lineas[0].cantidad").value(2))
                .andExpect(jsonPath("$.lineas[0].importeLinea").value("53.34"));
    }

    @Test
    @DisplayName("RULE-021 «−» en 1 quita la línea")
    void menosEnUnoQuitaLaLinea() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 1);
        long linea = linea(yo, 1);
        long carritos = carritos();
        decrementar(yo, linea).andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas", hasSize(0)))
                .andExpect(jsonPath("$.unidades").value(0))
                .andExpect(jsonPath("$.total").value("0.00"));
        org.assertj.core.api.Assertions.assertThat(carritos()).as("el carrito sigue existiendo").isEqualTo(carritos);
    }

    @Test
    @DisplayName("RULE-021 «+» en 99 se rechaza")
    void masEnNoventaYNueve() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 99);
        long linea = linea(yo, 1);
        incrementar(yo, linea).andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Cantidad máxima alcanzada"));
        ver(yo).andExpect(jsonPath("$.lineas[0].cantidad").value(99));
    }

    @Test
    @DisplayName("FR-011 escribir la cantidad")
    void escribirLaCantidad() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2);
        anadir(yo, 2, 1);
        cambiarCantidad(yo, linea(yo, 1), "5").andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas[0].cantidad").value(5))
                .andExpect(jsonPath("$.lineas[0].importeLinea").value("133.35"))
                .andExpect(jsonPath("$.total").value("196.43"))
                .andExpect(jsonPath("$.unidades").value(6));
    }

    @ParameterizedTest(name = "cantidad = {0}")
    @ValueSource(strings = {"0", "-3", "100", "null", "\"abc\"", "1.5"})
    @DisplayName("FR-011 RULE-009 escribir una cantidad no válida se rechaza")
    void escribirCantidadNoValida(String cantidad) throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2);
        cambiarCantidad(yo, linea(yo, 1), cantidad).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("cantidad"));
        ver(yo).andExpect(jsonPath("$.lineas[0].cantidad").value(2));
    }

    @Test
    @DisplayName("FR-012 quitar una línea")
    void quitarUnaLinea() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2);
        anadir(yo, 2, 1);
        quitar(yo, linea(yo, 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas", hasSize(1)))
                .andExpect(jsonPath("$.lineas[0].libroId").value(2))
                .andExpect(jsonPath("$.total").value("63.08"));
    }

    @Test
    @DisplayName("FR-015 una línea ya quitada responde que ya no está")
    void lineaYaQuitada() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2);
        long linea = linea(yo, 1);
        quitar(yo, linea).andExpect(status().isOk());
        quitar(yo, linea).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("La línea ya no está en el carrito"));
        incrementar(yo, linea).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("FR-015 sin carrito, cualquier línea responde que ya no está")
    void sinCarrito() throws Exception {
        incrementar(visitante(), 1).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("La línea ya no está en el carrito"));
    }
}
