package bookstore.comun.identidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import bookstore.ContenedoresPrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Iniciar sesión con las cuentas de prueba (004: FR-005, FR-011, FR-012, SC-007; research R3, R4). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ContenedoresPrueba.class)
@Transactional
@DisplayName("004 · identidad mínima · iniciar sesión")
class AutenticacionIT {

    private static final String CONTRASENA = "contrasena-de-prueba-004";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    /** CSRF como el navegador (D08): cookie XSRF-TOKEN y la cabecera con el mismo valor; nunca csrf(). */
    private MockHttpServletRequestBuilder conCsrf(MockHttpServletRequestBuilder peticion) {
        String token = UUID.randomUUID().toString();
        return peticion.cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token);
    }

    private static String cuerpo(String usuario, String contrasena) {
        return "{\"usuario\":\"%s\",\"contrasena\":\"%s\"}".formatted(usuario, contrasena);
    }

    private ResultActions iniciar(String usuario, String contrasena) throws Exception {
        return mvc.perform(conCsrf(post("/api/sesion")).contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(usuario, contrasena)));
    }

    private static String sha256(String valor) throws Exception {
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    @DisplayName("FR-005 con usuario y contraseña correctos se inicia sesión")
    void correcto() throws Exception {
        Cookie sesion = iniciar("cliente1", CONTRASENA).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("cliente1"))
                .andExpect(jsonPath("$.carrito.total").value("0.00"))
                .andExpect(jsonPath("$.avisos").isArray())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                // Cookie de sesión del navegador: sin Max-Age, se borra al cerrarlo (FR-009, R3).
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, hasItem(allOf(startsWith("SESION="),
                        containsString("Path=/api"), containsString("HttpOnly"), containsString("SameSite=Lax"),
                        not(containsString("Max-Age"))))))
                .andReturn().getResponse().getCookie("SESION");

        mvc.perform(get("/api/sesion").cookie(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("cliente1"));
        mvc.perform(get("/api/sesion")).andExpect(status().isOk()).andExpect(jsonPath("$.usuario", nullValue()));
    }

    @Test
    @DisplayName("FR-005 usuario inexistente y contraseña incorrecta dan el mismo 401")
    void mensajeUnico() throws Exception {
        String incorrecta = iniciar("cliente1", "no-es-esta").andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Usuario o contraseña incorrectos"))
                .andExpect(cookie().doesNotExist("SESION"))
                .andReturn().getResponse().getContentAsString();
        String inexistente = iniciar("nadie-se-llama-asi", CONTRASENA).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(inexistente).isEqualTo(incorrecta);
    }

    @Test
    @DisplayName("FR-005 falta el usuario o la contraseña: 400 y no se inicia sesión")
    void faltanDatos() throws Exception {
        mvc.perform(conCsrf(post("/api/sesion")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuario\":\"cliente1\",\"contrasena\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-011 tras 5 fallos la cuenta se bloquea 15 minutos, aunque la contraseña sea correcta")
    void bloqueo() throws Exception {
        for (int i = 0; i < 4; i++) {
            iniciar("cliente2", "no-es-esta").andExpect(status().isUnauthorized());
        }
        // Con 4 fallos todavía entra, y el acierto vuelve a contar desde cero.
        iniciar("cliente2", CONTRASENA).andExpect(status().isOk());
        for (int i = 0; i < 5; i++) {
            iniciar("cliente2", "no-es-esta").andExpect(status().isUnauthorized());
        }
        String bloqueada = iniciar("cliente2", CONTRASENA).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String incorrecta = iniciar("cliente3", "no-es-esta").andReturn().getResponse().getContentAsString();
        assertThat(bloqueada).isEqualTo(incorrecta);
        assertThat(jdbc.queryForObject("""
                select bloqueado_hasta between now() + interval '14 minutes' and now() + interval '16 minutes'
                from usuario where nombre_usuario = 'cliente2'""", Boolean.class)).isTrue();

        // Pasados los 15 minutos, vuelve a entrar.
        jdbc.update("update usuario set bloqueado_hasta = now() - interval '1 second' where nombre_usuario = 'cliente2'");
        iniciar("cliente2", CONTRASENA).andExpect(status().isOk());
    }

    @Test
    @DisplayName("FR-012 cada inicio de sesión emite un token nuevo y la base de datos solo guarda su hash")
    void tokenNuevo() throws Exception {
        Cookie primera = iniciar("cliente1", CONTRASENA).andReturn().getResponse().getCookie("SESION");
        // Aunque el navegador ya tuviera una sesión, iniciar sesión la cambia (no se puede fijar de antemano).
        Cookie segunda = mvc.perform(conCsrf(post("/api/sesion")).cookie(primera)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo("cliente1", CONTRASENA)))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("SESION");
        assertThat(segunda.getValue()).isNotEqualTo(primera.getValue()).matches("[A-Za-z0-9_-]{43}");

        List<String> guardados = jdbc.queryForList("select token_hash from sesion", String.class);
        assertThat(guardados).contains(sha256(segunda.getValue()))
                .doesNotContain(segunda.getValue(), primera.getValue(), sha256(primera.getValue()));
        mvc.perform(get("/api/sesion").cookie(primera)).andExpect(jsonPath("$.usuario", nullValue()));
    }

    @Test
    @DisplayName("FR-012 sin token CSRF no se inicia ni se cierra sesión")
    void sinCsrf() throws Exception {
        mvc.perform(post("/api/sesion").contentType(MediaType.APPLICATION_JSON).content(cuerpo("cliente1", CONTRASENA)))
                .andExpect(status().isForbidden());
        Cookie sesion = iniciar("cliente1", CONTRASENA).andReturn().getResponse().getCookie("SESION");
        mvc.perform(delete("/api/sesion").cookie(sesion)).andExpect(status().isForbidden());
        mvc.perform(get("/api/sesion").cookie(sesion)).andExpect(jsonPath("$.usuario").value("cliente1"));
    }

    @Test
    @DisplayName("FR-012 con sesión, el token CSRF no cambia en cada petición")
    void csrfEstableConSesion() throws Exception {
        Cookie sesion = iniciar("cliente1", CONTRASENA).andReturn().getResponse().getCookie("SESION");
        Cookie xsrf = new Cookie("XSRF-TOKEN", UUID.randomUUID().toString());
        mvc.perform(get("/api/carrito").cookie(sesion, xsrf)).andExpect(status().isOk())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE, everyItem(not(startsWith("XSRF-TOKEN=")))));
        // Y una operación inmediatamente después, con el mismo token, se acepta.
        mvc.perform(post("/api/carrito/lineas").cookie(sesion, xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                .contentType(MediaType.APPLICATION_JSON).content("{\"libroId\":1,\"cantidad\":1}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("SC-007 las contraseñas de las cuentas de prueba se guardan con bcrypt y nunca en claro")
    void bcrypt() {
        List<String> resumenes = jdbc.queryForList(
                "select contrasena_hash from usuario where nombre_usuario like 'cliente_'", String.class);
        assertThat(resumenes).hasSize(9)
                .allSatisfy(r -> assertThat(r).startsWith("{bcrypt}$2").doesNotContain(CONTRASENA));
    }
}
