package bookstore.carrito;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** El carrito de la cuenta: el mismo en todos los navegadores y solo de su dueño (004: FR-008 a FR-010). */
@DisplayName("004 · el carrito pertenece a la cuenta")
class SesionCarritoIT extends ApiCarritoIT {

    @Test
    @DisplayName("RULE-022 FR-008 un cliente ve y cambia el mismo carrito desde dos navegadores")
    void dosNavegadores() throws Exception {
        Cookie a = sesion("cliente1");
        anadir(a, 1, 2).andExpect(status().isOk());
        Cookie b = sesion("cliente1");
        ver(b).andExpect(jsonPath("$.lineas", hasSize(1))).andExpect(jsonPath("$.total").value("53.34"));

        cambiarCantidad(b, lineaDeCuenta("cliente1", 1), "3").andExpect(status().isOk());
        ver(a).andExpect(jsonPath("$.lineas[0].cantidad").value(3)).andExpect(jsonPath("$.total").value("80.01"));
    }

    @Test
    @DisplayName("RULE-022 FR-010 un cliente no ve ni cambia el carrito de otra cuenta")
    void otraCuenta() throws Exception {
        anadir(sesion("cliente1"), 1, 2).andExpect(status().isOk());
        long ajena = lineaDeCuenta("cliente1", 1);
        Cookie otro = sesion("cliente2");

        ver(otro).andExpect(jsonPath("$.lineas", hasSize(0)));
        quitar(otro, ajena).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("La línea ya no está en el carrito"));
        incrementar(otro, ajena).andExpect(status().isNotFound());
        ver(sesion("cliente1")).andExpect(jsonPath("$.lineas[0].cantidad").value(2));
    }

    @Test
    @DisplayName("RULE-022 FR-010 con sesión no se usa ningún carrito de visitante, aunque llegue su cookie")
    void conSesionNoHayVisitante() throws Exception {
        Cookie v = visitante();
        anadir(v, 3, 1).andExpect(status().isOk());
        Cookie s = sesion("cliente1");

        // El navegador envía la sesión y una cookie CARRITO de un visitante: manda la cuenta.
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/carrito")
                .cookie(s, v)).andExpect(jsonPath("$.lineas", hasSize(0)));
        anadir(s, 1, 1).andExpect(status().isOk());
        ver(v).andExpect(jsonPath("$.lineas", hasSize(1))).andExpect(jsonPath("$.lineas[0].libroId").value(3));
    }
}
