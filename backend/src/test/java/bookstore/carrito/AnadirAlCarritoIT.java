package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

/** US1: añadir un libro y ver su importe (FR-001 a FR-009, FR-016, FR-017). */
class AnadirAlCarritoIT extends ApiCarritoIT {

    @Test
    @DisplayName("RULE-019 el carrito se crea con el primer libro y se reutiliza")
    void seCreaConElPrimerLibro() throws Exception {
        long antes = carritos();
        Cookie yo = visitante();
        assertThat(yo).as("GET sin cookie emite CARRITO").isNotNull();
        ver(yo).andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas", hasSize(0)))
                .andExpect(jsonPath("$.total").value("0.00"));
        assertThat(carritos()).as("consultar no crea el carrito").isEqualTo(antes);

        anadir(yo, 1, 1).andExpect(status().isOk());
        anadir(yo, 2, 1).andExpect(status().isOk());
        assertThat(carritos()).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("RULE-004 RULE-005 importes de los escenarios de la US1")
    void importesDeLaUs1() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2).andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas[0].libroId").value(1))
                .andExpect(jsonPath("$.lineas[0].titulo", startsWith("Materials, Structures, and Standards")))
                .andExpect(jsonPath("$.lineas[0].miniatura").value("/imagenes/libros/1-mini.jpg"))
                .andExpect(jsonPath("$.lineas[0].importeUnitario").value("26.67"))
                .andExpect(jsonPath("$.lineas[0].cantidad").value(2))
                .andExpect(jsonPath("$.lineas[0].importeLinea").value("53.34"))
                .andExpect(jsonPath("$.total").value("53.34"))
                .andExpect(jsonPath("$.moneda").value("EUR"));
        anadir(yo, 2, 1).andExpect(jsonPath("$.lineas[1].importeLinea").value("63.08"))
                .andExpect(jsonPath("$.total").value("116.42"));
        // D06, Cambio intencionado: el legacy mostraba 110.31.
        anadir(yo, 11, 2).andExpect(jsonPath("$.lineas[2].importeLinea").value("110.30"))
                .andExpect(jsonPath("$.total").value("226.72"));
    }

    @Test
    @DisplayName("RULE-020 el importe unitario queda congelado")
    void importeCongelado() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 1);
        jdbc.update("update libro set descuento = 50 where id in (1, 6)");
        anadir(yo, 1, 1).andExpect(jsonPath("$.lineas[0].importeUnitario").value("26.67"));
        anadir(yo, 6, 1).andExpect(jsonPath("$.lineas[1].importeUnitario").value("12.50"));
        ver(yo).andExpect(jsonPath("$.lineas[0].importeUnitario").value("26.67"))
                .andExpect(jsonPath("$.total").value("65.84"));
    }

    @Test
    @DisplayName("FR-005 añadir un libro que ya está suma la cantidad a su línea")
    void sumaALaLinea() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2);
        anadir(yo, 1, 3).andExpect(jsonPath("$.lineas", hasSize(1)))
                .andExpect(jsonPath("$.lineas[0].cantidad").value(5))
                .andExpect(jsonPath("$.lineas[0].importeUnitario").value("26.67"));

        anadir(yo, 2, 98);
        anadir(yo, 2, 2).andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Cantidad máxima alcanzada"));
        ver(yo).andExpect(jsonPath("$.lineas[1].cantidad").value(98));
    }

    @ParameterizedTest(name = "cantidad = {0}")
    @ValueSource(strings = {"0", "-3", "100", "null", "\"\"", "\"abc\"", "1.5"})
    @DisplayName("RULE-009 la cantidad debe ser un entero entre 1 y 99")
    void cantidadNoValida(String cantidad) throws Exception {
        Cookie yo = visitante();
        anadir(yo, 2, 1);
        anadirJson(yo, "{\"libroId\":1,\"cantidad\":" + cantidad + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Parámetros no válidos"))
                .andExpect(jsonPath("$.errores[0].campo").value("cantidad"));
        ver(yo).andExpect(jsonPath("$.lineas", hasSize(1))).andExpect(jsonPath("$.unidades").value(1));
    }

    @Test
    @DisplayName("RULE-009 sin cantidad se rechaza")
    void sinCantidad() throws Exception {
        anadirJson(visitante(), "{\"libroId\":1}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("cantidad"));
    }

    @Test
    @DisplayName("RULE-026 un precio enviado por el cliente se ignora (constitución IV)")
    void precioDelClienteIgnorado() throws Exception {
        anadirJson(visitante(), "{\"libroId\":1,\"cantidad\":2,\"importeUnitario\":\"0.01\",\"total\":\"0.02\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas[0].importeUnitario").value("26.67"))
                .andExpect(jsonPath("$.total").value("53.34"));
    }

    @Test
    @DisplayName("RULE-010 un visitante sin cuenta puede añadir")
    void sinCuenta() throws Exception {
        mvc.perform(conCsrf(post("/api/carrito/lineas"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"libroId\":1,\"cantidad\":1}"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(CookieCarrito.NOMBRE))
                .andExpect(jsonPath("$.unidades").value(1));
    }

    @Test
    @DisplayName("RULE-031 FR-009 las líneas salen en orden de alta")
    void ordenDeAlta() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 5, 1);
        anadir(yo, 1, 1);
        anadir(yo, 3, 1);
        anadir(yo, 1, 2).andExpect(jsonPath("$.lineas[*].libroId", contains(5, 1, 3)));
        ver(yo).andExpect(jsonPath("$.lineas[*].libroId", contains(5, 1, 3)));
    }

    @Test
    @DisplayName("FR-015 un libro que no existe se rechaza y no crea el carrito")
    void libroInexistente() throws Exception {
        long antes = carritos();
        anadir(visitante(), 999, 1).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Libro no encontrado"));
        assertThat(carritos()).isEqualTo(antes);
    }

    @Test
    @DisplayName("FR-016 como mucho 50 libros distintos")
    void cincuentaLineas() throws Exception {
        Cookie yo = visitante();
        for (long libro = 1; libro <= 50; libro++) {
            anadir(yo, libro, 1).andExpect(status().isOk());
        }
        anadir(yo, 51, 1).andExpect(status().isConflict()).andExpect(jsonPath("$.title").value("Carrito lleno"));
        anadir(yo, 1, 1).andExpect(status().isOk()).andExpect(jsonPath("$.lineas[0].cantidad").value(2));
        ver(yo).andExpect(jsonPath("$.lineas", hasSize(50)));
    }

    @Test
    @DisplayName("RULE-029 unidades = suma de las cantidades")
    void unidades() throws Exception {
        Cookie yo = visitante();
        ver(yo).andExpect(jsonPath("$.unidades").value(0));
        anadir(yo, 1, 2);
        anadir(yo, 2, 1).andExpect(jsonPath("$.unidades").value(3))
                .andExpect(jsonPath("$.limites.cantidadMaxima").value(99))
                .andExpect(jsonPath("$.limites.lineasMaximas").value(50));
    }
}
