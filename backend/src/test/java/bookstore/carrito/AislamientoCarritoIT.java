package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** RULE-022, FR-013, FR-014: cada visitante ve y cambia solo su carrito, y solo con el token CSRF. */
class AislamientoCarritoIT extends ApiCarritoIT {

    @Autowired EntityManager em;

    @Test
    @DisplayName("RULE-022 un visitante no ve ni cambia el carrito de otro")
    void aislamiento() throws Exception {
        Cookie a = visitante();
        Cookie b = visitante();
        assertThat(a.getValue()).isNotEqualTo(b.getValue());
        anadir(a, 1, 3);
        long lineaDeA = linea(a, 1);

        ver(b).andExpect(jsonPath("$.lineas", hasSize(0)));
        incrementar(b, lineaDeA).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("La línea ya no está en el carrito"));
        decrementar(b, lineaDeA).andExpect(status().isNotFound());
        cambiarCantidad(b, lineaDeA, "7").andExpect(status().isNotFound());
        quitar(b, lineaDeA).andExpect(status().isNotFound());
        // B sí tiene carrito y una línea propia: tampoco así llega a la de A.
        anadir(b, 2, 1);
        incrementar(b, lineaDeA).andExpect(status().isNotFound());

        ver(a).andExpect(jsonPath("$.lineas", hasSize(1))).andExpect(jsonPath("$.lineas[0].cantidad").value(3));
    }

    @Test
    @DisplayName("RULE-022 el carrito se recupera tras vaciar la caché de datos")
    void seRecupera() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2);
        anadir(yo, 22, 1);
        em.flush();
        em.clear();
        ver(new Cookie(CookieCarrito.NOMBRE, yo.getValue()))
                .andExpect(jsonPath("$.lineas", hasSize(2)))
                .andExpect(jsonPath("$.total").value("78.56"));
    }

    @Test
    @DisplayName("FR-014 sin token CSRF no se modifica nada")
    void sinCsrf() throws Exception {
        Cookie yo = visitante();
        anadir(yo, 1, 2);
        long linea = linea(yo, 1);
        List<MockHttpServletRequestBuilder> peticiones = List.of(
                post("/api/carrito/lineas").contentType(MediaType.APPLICATION_JSON).content("{\"libroId\":2,\"cantidad\":1}"),
                post("/api/carrito/lineas/{id}/incremento", linea),
                post("/api/carrito/lineas/{id}/decremento", linea),
                put("/api/carrito/lineas/{id}/cantidad", linea).contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":9}"),
                delete("/api/carrito/lineas/{id}", linea));
        for (MockHttpServletRequestBuilder p : peticiones) {
            mvc.perform(p.cookie(yo)).andExpect(status().isForbidden());
        }
        ver(yo).andExpect(jsonPath("$.lineas", hasSize(1))).andExpect(jsonPath("$.lineas[0].cantidad").value(2));
    }

    @Test
    @DisplayName("FR-013 cookie de sesión HttpOnly y respuestas sin caché")
    void cookieYCache() throws Exception {
        mvc.perform(get("/api/carrito"))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(startsWith("CARRITO="),
                        containsString("; Path=/api"), containsString("; HttpOnly"), containsString("; SameSite=Lax")))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, everyItem(not(containsString("Max-Age")))))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")));
    }

    @Test
    @DisplayName("FR-013 una cookie con formato no válido se trata como ausente")
    void cookieNoValida() throws Exception {
        mvc.perform(get("/api/carrito").cookie(new Cookie(CookieCarrito.NOMBRE, "x' or 1=1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas", hasSize(0)))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(startsWith("CARRITO="))));
    }
}
