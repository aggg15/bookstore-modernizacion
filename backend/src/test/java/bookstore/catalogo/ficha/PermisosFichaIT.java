package bookstore.catalogo.ficha;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * P0 RULE-018 (002 FR-015, FR-021, T018): desde el catálogo nadie crea, edita ni borra reseñas, ni edita o
 * borra comentarios. En el legacy solo el administrador veía «Edit» y «Delete» y el servidor no lo
 * comprobaba; aquí el servidor lo rechaza siempre, también a un administrador.
 */
class PermisosFichaIT extends FichaApiIT {

    private static final Map<String, List<HttpMethod>> ESCRITURAS = Map.of(
            "/api/catalogo/libros/1/resenas", List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE),
            "/api/catalogo/libros/1/resenas/0", List.of(HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE),
            "/api/catalogo/libros/1/comentarios/-2", List.of(HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE),
            "/api/catalogo/libros/1", List.of(HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE));

    /** Visitante, cliente y administrador (la identidad real llega con 004). */
    private static final Map<String, RequestPostProcessor> QUIENES = Map.of(
            "visitante", r -> r,
            "cliente", user("cliente").roles("CLIENTE"),
            "administrador", user("admin").roles("ADMIN", "ADMINISTRADOR"));

    private List<Map<String, Object>> estado() {
        return jdbc.queryForList("""
                select 'r' as t, id, texto, revisor from resena_editorial where libro_id = 1
                union all select 'c', id, texto, null from comentario where libro_id = 1
                order by t, id""");
    }

    @Test
    @DisplayName("RULE-018 nadie crea, edita ni borra reseñas, ni edita o borra comentarios, desde la API")
    void resenasYComentariosDeSoloLectura() throws Exception {
        List<Map<String, Object>> antes = estado();
        for (var ruta : ESCRITURAS.entrySet()) {
            for (HttpMethod metodo : ruta.getValue()) {
                for (var quien : QUIENES.entrySet()) {
                    for (boolean conToken : new boolean[] {false, true}) {
                        MockHttpServletRequestBuilder peticion = request(metodo, ruta.getKey())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"texto\":\"Cambiado\",\"revisor\":\"Otro\"}")
                                .with(quien.getValue());
                        if (conToken) {
                            // Token CSRF válido, como lo envía el navegador (cookie y cabecera, D08). No se
                            // usa csrf() de spring-security-test: cambia el repositorio de tokens del
                            // contexto compartido y las pruebas del carrito reciben 403 (como en 003).
                            peticion = peticion.cookie(new Cookie("XSRF-TOKEN", "token-de-prueba"))
                                    .header("X-XSRF-TOKEN", "token-de-prueba");
                        }
                        int estado = mvc.perform(peticion).andReturn().getResponse().getStatus();
                        assertThat(estado)
                                .as("%s %s como %s %s", metodo, ruta.getKey(), quien.getKey(),
                                        conToken ? "con CSRF" : "sin CSRF")
                                .isBetween(400, 499);
                    }
                }
            }
        }
        assertThat(estado()).isEqualTo(antes);
    }

    // --- Historia 3 (T024): comentar y valorar exige sesión, comprobada en el servidor (FR-016) ---

    @Test
    @DisplayName("RULE-010 sin sesión no se puede comentar ni valorar, aunque se llame directamente a la API")
    void sinSesionNoSeEscribe() throws Exception {
        long comentarios = contar("select count(*) from comentario where libro_id = 4");
        publicarComentario(4, "{\"texto\":\"Muy útil\"}").andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Inicia sesión para continuar"));
        valorar(4, "4").andExpect(status().isUnauthorized());
        // Un usuario de spring-security-test no es una sesión de la tienda: también se rechaza.
        mvc.perform(conCsrf(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/catalogo/libros/4/comentarios")).with(user("cliente").roles("CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Muy útil\"}"))
                .andExpect(status().isUnauthorized());
        assertThat(contar("select count(*) from comentario where libro_id = 4")).isEqualTo(comentarios);
        assertThat(contar("select count(*) from valoracion where libro_id = 4")).isZero();
    }

    @Test
    @DisplayName("RULE-010 con sesión pero sin token CSRF no se comenta ni se valora (403)")
    void sinCsrfNoSeEscribe() throws Exception {
        Cookie s = sesion("cliente1");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/catalogo/libros/4/comentarios").cookie(s)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Muy útil\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/catalogo/libros/4/valoracion").cookie(s)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"valor\":4}"))
                .andExpect(status().isForbidden());
        assertThat(contar("select count(*) from valoracion where libro_id = 4")).isZero();
    }
}
