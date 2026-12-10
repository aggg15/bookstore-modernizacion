package bookstore.carrito;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import bookstore.ContenedoresPrueba;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base de las pruebas de la API del carrito (T013): PostgreSQL 18 con el catálogo migrado, MockMvc y
 * ayudas para pedir como un visitante concreto (su cookie {@code CARRITO}) y con el token CSRF (D08).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ContenedoresPrueba.class)
@Transactional
abstract class ApiCarritoIT {

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;

    private Cookie xsrf;

    /**
     * Añade el token CSRF como lo hace el navegador (D08): la cookie {@code XSRF-TOKEN} que emite el
     * servidor y su valor en la cabecera {@code X-XSRF-TOKEN}.
     */
    protected MockHttpServletRequestBuilder conCsrf(MockHttpServletRequestBuilder peticion) throws Exception {
        if (xsrf == null) {
            xsrf = mvc.perform(get("/api/carrito")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        }
        return peticion.cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue());
    }

    /** Un visitante nuevo: la cookie que emite {@code GET /api/carrito} sin cookie. */
    protected Cookie visitante() throws Exception {
        return mvc.perform(get("/api/carrito")).andReturn().getResponse().getCookie(CookieCarrito.NOMBRE);
    }

    protected ResultActions ver(Cookie visitante) throws Exception {
        return mvc.perform(get("/api/carrito").cookie(visitante));
    }

    /** Añade con un cuerpo JSON literal, para probar también cuerpos no válidos. */
    protected ResultActions anadirJson(Cookie visitante, String cuerpo) throws Exception {
        return mvc.perform(conCsrf(post("/api/carrito/lineas")).cookie(visitante)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    protected ResultActions anadir(Cookie visitante, long libroId, int cantidad) throws Exception {
        return anadirJson(visitante, "{\"libroId\":%d,\"cantidad\":%d}".formatted(libroId, cantidad));
    }

    protected ResultActions incrementar(Cookie visitante, long lineaId) throws Exception {
        return mvc.perform(conCsrf(post("/api/carrito/lineas/{id}/incremento", lineaId)).cookie(visitante));
    }

    protected ResultActions decrementar(Cookie visitante, long lineaId) throws Exception {
        return mvc.perform(conCsrf(post("/api/carrito/lineas/{id}/decremento", lineaId)).cookie(visitante));
    }

    protected ResultActions cambiarCantidad(Cookie visitante, long lineaId, String cantidad) throws Exception {
        return mvc.perform(conCsrf(put("/api/carrito/lineas/{id}/cantidad", lineaId)).cookie(visitante)
                .contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":" + cantidad + "}"));
    }

    protected ResultActions quitar(Cookie visitante, long lineaId) throws Exception {
        return mvc.perform(conCsrf(delete("/api/carrito/lineas/{id}", lineaId)).cookie(visitante));
    }

    /** Id de la línea del libro en el carrito del visitante. */
    protected long linea(Cookie visitante, long libroId) {
        return jdbc.queryForObject("""
                select l.id from linea_carrito l join carrito c on c.id = l.carrito_id
                where c.propietario_hash = ? and l.libro_id = ?""",
                Long.class, CookieCarrito.hash(visitante.getValue()), libroId);
    }

    protected long carritos() {
        return jdbc.queryForObject("select count(*) from carrito", Long.class);
    }
}
