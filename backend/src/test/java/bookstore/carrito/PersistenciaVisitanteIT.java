package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

/** US1 de 004: el carrito del visitante sigue ahí al volver y caduca a los 30 días sin cambios. */
@DisplayName("004 · US1 · el carrito del visitante sigue ahí al volver")
class PersistenciaVisitanteIT extends ApiCarritoIT {

    @Autowired CaducidadCarritos caducidad;

    private void envejecer(Cookie visitante, String intervalo) {
        jdbc.update("update carrito set actualizado_en = now() - ?::interval where propietario_hash = ?",
                intervalo, CookieCarrito.hash(visitante.getValue()));
    }

    private boolean recienCambiado(Cookie visitante) {
        return jdbc.queryForObject("select actualizado_en > now() - interval '1 day' from carrito where propietario_hash = ?",
                Boolean.class, CookieCarrito.hash(visitante.getValue()));
    }

    @Test
    @DisplayName("RULE-022 la cookie CARRITO dura 30 días y se renueva al cambiar el carrito")
    void cookieDuradera() throws Exception {
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(
                        startsWith("CARRITO=" + v.getValue() + ";"), containsString("Max-Age=2592000"),
                        containsString("Path=/api"), containsString("HttpOnly"), containsString("SameSite=Lax")))));
        incrementar(v, linea(v, 1)).andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                hasItem(allOf(startsWith("CARRITO=" + v.getValue() + ";"), containsString("Max-Age=2592000")))));
        // Solo verlo no renueva nada (FR-003).
        ver(v).andExpect(status().isOk())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, everyItem(not(startsWith("CARRITO=")))));
    }

    @Test
    @DisplayName("RULE-022 RULE-010 tras cerrar el navegador, la misma cookie recupera el carrito sin cuenta")
    void trasCerrarElNavegador() throws Exception {
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk());
        // Un navegador reabierto solo conserva la cookie CARRITO (duradera); nada de sesión ni de cuenta.
        ver(new Cookie(CookieCarrito.NOMBRE, v.getValue())).andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas", hasSize(1)))
                .andExpect(jsonPath("$.lineas[0].libroId").value(1))
                .andExpect(jsonPath("$.lineas[0].cantidad").value(2))
                .andExpect(jsonPath("$.total").value("53.34"));
    }

    @Test
    @DisplayName("FR-003 un carrito de visitante sin cambios en 30 días caduca y se borra")
    void caduca() throws Exception {
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk());
        envejecer(v, "31 days");
        ver(v).andExpect(status().isOk()).andExpect(jsonPath("$.lineas", hasSize(0)))
                .andExpect(jsonPath("$.total").value("0.00"));
        assertThat(jdbc.queryForObject("select count(*) from carrito where propietario_hash = ?", Long.class,
                CookieCarrito.hash(v.getValue()))).isZero();
    }

    @Test
    @DisplayName("FR-003 un carrito de visitante con 29 días sin cambios sigue ahí")
    void noCaducaAntes() throws Exception {
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk());
        envejecer(v, "29 days");
        ver(v).andExpect(jsonPath("$.lineas", hasSize(1)));
    }

    @Test
    @DisplayName("FR-003 ver el carrito no renueva la caducidad; cambiarlo sí")
    void soloCambiarRenueva() throws Exception {
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk());
        envejecer(v, "10 days");
        ver(v).andExpect(status().isOk());
        assertThat(recienCambiado(v)).isFalse();
        incrementar(v, linea(v, 1)).andExpect(status().isOk());
        assertThat(recienCambiado(v)).isTrue();
    }

    @Test
    @DisplayName("RULE-029 FR-003 la tarea de caducidad borra los carritos de visitante caducados y no los de cuenta")
    void tareaDeCaducidad() throws Exception {
        Cookie caducado = visitante();
        anadir(caducado, 1, 1).andExpect(status().isOk());
        envejecer(caducado, "31 days");
        Cookie vigente = visitante();
        anadir(vigente, 2, 1).andExpect(status().isOk());
        long cuenta = jdbc.queryForObject("""
                insert into carrito (usuario_id, actualizado_en)
                values ((select id from usuario where nombre_usuario = 'cliente1'), now() - interval '90 days')
                returning id""", Long.class);

        caducidad.borrarCaducados();

        assertThat(jdbc.queryForObject("select count(*) from carrito where propietario_hash = ?", Long.class,
                CookieCarrito.hash(caducado.getValue()))).isZero();
        assertThat(jdbc.queryForObject("select count(*) from carrito where propietario_hash = ?", Long.class,
                CookieCarrito.hash(vigente.getValue()))).isOne();
        assertThat(jdbc.queryForObject("select count(*) from carrito where id = ?", Long.class, cuenta)).isOne();
    }
}
