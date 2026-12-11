package bookstore.carrito;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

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
        mvc.perform(get("/api/carrito")
                .cookie(s, v)).andExpect(jsonPath("$.lineas", hasSize(0)));
        anadir(s, 1, 1).andExpect(status().isOk());
        ver(v).andExpect(jsonPath("$.lineas", hasSize(1))).andExpect(jsonPath("$.lineas[0].libroId").value(3));
    }

    // --- US3: cerrar sesión (T024) ---

    @Test
    @DisplayName("RULE-022 al cerrar sesión el navegador queda como un visitante nuevo y la cuenta conserva su carrito")
    void dejaUnVisitanteNuevo() throws Exception {
        Cookie s = sesion("cliente1");
        anadir(s, 1, 2).andExpect(status().isOk());

        cerrarSesion(s).andExpect(status().isNoContent())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(startsWith("SESION=;"),
                        containsString("Max-Age=0")))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(startsWith("CARRITO=;"),
                        containsString("Max-Age=0")))));
        // La cookie antigua ya no da acceso a la cuenta: es un visitante sin carrito.
        mvc.perform(get("/api/sesion").cookie(s)).andExpect(jsonPath("$.usuario", nullValue()));
        ver(s).andExpect(jsonPath("$.lineas", hasSize(0)));
        // Al volver a iniciar sesión, el carrito sigue ahí.
        ver(sesion("cliente1")).andExpect(jsonPath("$.lineas[0].cantidad").value(2))
                .andExpect(jsonPath("$.total").value("53.34"));
    }

    @Test
    @DisplayName("RULE-022 tras cerrar sesión, una operación sobre una línea de la cuenta da 404 y no cambia nada")
    void pestanaAbierta() throws Exception {
        Cookie s = sesion("cliente1");
        anadir(s, 1, 2).andExpect(status().isOk());
        long linea = lineaDeCuenta("cliente1", 1);
        cerrarSesion(s).andExpect(status().isNoContent());

        incrementar(s, linea).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("La línea ya no está en el carrito"));
        quitar(s, linea).andExpect(status().isNotFound());
        ver(sesion("cliente1")).andExpect(jsonPath("$.lineas[0].cantidad").value(2));
    }

    @Test
    @DisplayName("RULE-022 cerrar sesión sin sesión responde 204 y no cambia nada")
    void cerrarSinSesion() throws Exception {
        cerrarSesion().andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("FR-009 30 minutos sin actividad cierran la sesión")
    void inactividad() throws Exception {
        Cookie s = sesion("cliente1");
        anadir(s, 1, 2).andExpect(status().isOk());
        jdbc.update("update sesion set ultimo_uso = now() - interval '29 minutes'");
        // Con 29 minutos sigue, y usarla renueva el plazo.
        mvc.perform(get("/api/sesion").cookie(s)).andExpect(jsonPath("$.usuario").value("cliente1"));

        jdbc.update("update sesion set ultimo_uso = now() - interval '31 minutes'");
        mvc.perform(get("/api/sesion").cookie(s)).andExpect(jsonPath("$.usuario", nullValue()))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(startsWith("SESION=;"))));
        ver(s).andExpect(jsonPath("$.lineas", hasSize(0)));
    }

    @Test
    @DisplayName("RULE-022 iniciar sesión con otra cuenta no le pasa el carrito de la primera")
    void otraCuentaSinCerrar() throws Exception {
        Cookie s = sesion("cliente1");
        anadir(s, 1, 2).andExpect(status().isOk());
        // Mismo navegador: llega con la sesión de cliente1 e inicia sesión como cliente2.
        Cookie otra = iniciarSesion("cliente2", CONTRASENA, s).andExpect(status().isOk())
                .andExpect(jsonPath("$.carrito.lineas", hasSize(0)))
                .andReturn().getResponse().getCookie("SESION");
        ver(otra).andExpect(jsonPath("$.lineas", hasSize(0)));
        // La sesión de cliente1 en ese navegador ya no existe.
        mvc.perform(get("/api/sesion").cookie(s)).andExpect(jsonPath("$.usuario", nullValue()));
        ver(sesion("cliente1")).andExpect(jsonPath("$.lineas[0].cantidad").value(2));
    }

    @Test
    @DisplayName("RULE-022 si la cuenta ya no existe, la sesión pasa a visitante")
    void cuentaBorrada() throws Exception {
        Cookie s = sesion("cliente1");
        jdbc.update("delete from usuario where nombre_usuario = 'cliente1'");
        mvc.perform(get("/api/sesion").cookie(s)).andExpect(jsonPath("$.usuario", nullValue()));
        ver(s).andExpect(status().isOk()).andExpect(jsonPath("$.lineas", hasSize(0)));
    }
}
