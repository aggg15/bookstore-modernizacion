package bookstore.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** P0 RULE-017 (FR-015, SC-006): nadie puede modificar el catálogo a través de la API. */
class CatalogoSoloLecturaIT extends ApiCatalogoIT {

    private static final List<String> RUTAS = List.of(
            "/api/catalogo/categorias", "/api/catalogo/categorias/9", "/api/catalogo/categorias/9/libros",
            "/api/catalogo/destacados", "/api/catalogo/libros");

    private static final List<HttpMethod> ESCRITURAS =
            List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE);

    private Map<String, Long> recuentos() {
        return Map.of(
                "libro", jdbc.queryForObject("select count(*) from libro", Long.class),
                "categoria", jdbc.queryForObject("select count(*) from categoria", Long.class),
                "categoria_relacionada", jdbc.queryForObject("select count(*) from categoria_relacionada", Long.class),
                "autor", jdbc.queryForObject("select count(*) from autor", Long.class));
    }

    @Test
    @DisplayName("RULE-017 el catálogo es de solo lectura para cualquiera")
    void soloLectura() throws Exception {
        Map<String, Long> antes = recuentos();
        for (String ruta : RUTAS) {
            for (HttpMethod metodo : ESCRITURAS) {
                for (boolean conToken : new boolean[] {false, true}) {
                    MockHttpServletRequestBuilder peticion = request(metodo, ruta)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"id\":9,\"nombre\":\"Cambiada\",\"titulo\":\"Cambiado\"}");
                    if (conToken) {
                        // Token CSRF válido, como lo envía el navegador (cookie y cabecera, D08).
                        peticion = peticion.cookie(new Cookie("XSRF-TOKEN", "token-de-prueba"))
                                .header("X-XSRF-TOKEN", "token-de-prueba");
                    }
                    int estado = mvc.perform(peticion).andReturn().getResponse().getStatus();
                    assertThat(estado)
                            .as("%s %s %s", metodo, ruta, conToken ? "con token CSRF" : "sin token CSRF")
                            .isIn(403, 405);
                }
            }
        }
        assertThat(recuentos()).isEqualTo(antes);
    }
}
