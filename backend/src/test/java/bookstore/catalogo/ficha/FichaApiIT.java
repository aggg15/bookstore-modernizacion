package bookstore.catalogo.ficha;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import bookstore.ContenedoresPrueba;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Base de las pruebas de la ficha (002): PostgreSQL 18 con los datos migrados y MockMvc. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ContenedoresPrueba.class)
@Transactional
abstract class FichaApiIT {

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;

    /** Libro de prueba sin comentarios ni reseñas (precio 10.00, sin descuento). */
    protected long crearLibro(String isbn) {
        return jdbc.queryForObject("""
                insert into libro (isbn, titulo, precio_lista, descuento) values (?, 'Libro de prueba', 10.00, 0)
                returning id""", Long.class, isbn);
    }

    /** Comentario con fecha fija: {@code minuto} ordena los de prueba. */
    protected void comentar(long libroId, String texto, int minuto) {
        jdbc.update("insert into comentario (libro_id, texto, creado_en) values (?, ?, ?::timestamptz)",
                libroId, texto, "2026-12-01T10:%02d:00Z".formatted(minuto));
    }

    protected void resenar(long libroId, String texto, int dia) {
        jdbc.update("insert into resena_editorial (libro_id, revisor, texto, creada_en) values (?, 'Revisor', ?, ?::timestamptz)",
                libroId, texto, "2026-11-%02dT10:00:00Z".formatted(dia));
    }

    // --- Historia 3 (comentar y valorar) con la sesión de 004 (contracts/sesion.openapi.yaml) ---

    /** Contraseña de las cuentas de prueba en las pruebas (src/test/resources/application.properties). */
    protected static final String CONTRASENA = "contrasena-de-prueba-004";

    /** CSRF como el navegador (D08): cookie XSRF-TOKEN y la cabecera con el mismo valor; nunca csrf(). */
    protected MockHttpServletRequestBuilder conCsrf(MockHttpServletRequestBuilder peticion) {
        String token = UUID.randomUUID().toString();
        return peticion.cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token);
    }

    /** Inicia sesión con una cuenta de prueba y devuelve la cookie SESION. */
    protected Cookie sesion(String usuario) throws Exception {
        return mvc.perform(conCsrf(post("/api/sesion")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"%s\",\"contrasena\":\"%s\"}".formatted(usuario, CONTRASENA)))
                .andReturn().getResponse().getCookie("SESION");
    }

    /** {@code POST .../comentarios} con CSRF y, si se da, la sesión. */
    protected ResultActions publicarComentario(long libroId, String cuerpo, Cookie... cookies) throws Exception {
        MockHttpServletRequestBuilder p = conCsrf(post("/api/catalogo/libros/{id}/comentarios", libroId))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        for (Cookie c : cookies) {
            p = p.cookie(c);
        }
        return mvc.perform(p);
    }

    /** {@code PUT .../valoracion} con CSRF y, si se da, la sesión. */
    protected ResultActions valorar(long libroId, String valor, Cookie... cookies) throws Exception {
        MockHttpServletRequestBuilder p = conCsrf(put("/api/catalogo/libros/{id}/valoracion", libroId))
                .contentType(MediaType.APPLICATION_JSON).content("{\"valor\":" + valor + "}");
        for (Cookie c : cookies) {
            p = p.cookie(c);
        }
        return mvc.perform(p);
    }

    protected long contar(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }
}
