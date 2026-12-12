package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThat;

import bookstore.ContenedoresPrueba;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Caso límite de la doble pulsación (004, research R6): peticiones HTTP reales y simultáneas, sin
 * transacción de prueba. Cuenta {@code cliente9}, que no usa ninguna otra prueba de integración.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ContenedoresPrueba.class)
@DisplayName("004 · US2 · dos inicios de sesión a la vez")
class ConcurrenciaSesionIT {

    private static final String USUARIO = "cliente9";
    private static final int PETICIONES = 4;

    @LocalServerPort int puerto;
    @Autowired JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();
    private String hashVisitante;

    @BeforeEach
    @AfterEach
    void limpiar() {
        jdbc.update("delete from carrito where usuario_id = (select id from usuario where nombre_usuario = ?)", USUARIO);
        jdbc.update("delete from sesion where usuario_id = (select id from usuario where nombre_usuario = ?)", USUARIO);
        jdbc.update("update usuario set intentos_fallidos = 0, bloqueado_hasta = null where nombre_usuario = ?", USUARIO);
        if (hashVisitante != null) {
            jdbc.update("delete from carrito where propietario_hash = ?", hashVisitante);
        }
    }

    private HttpRequest.Builder peticion(String ruta, Map<String, String> cookies) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .header("Content-Type", "application/json");
        if (!cookies.isEmpty()) {
            b.header("Cookie", "CARRITO=" + cookies.get("CARRITO") + "; XSRF-TOKEN=" + cookies.get("XSRF-TOKEN"))
                    .header("X-XSRF-TOKEN", cookies.get("XSRF-TOKEN"));
        }
        return b;
    }

    private int post(String ruta, String cuerpo, Map<String, String> cookies) throws Exception {
        return http.send(peticion(ruta, cookies).POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    @DisplayName("RULE-019 dos inicios de sesión a la vez combinan una sola vez")
    void unaSolaVez() throws Exception {
        HttpResponse<String> r = http.send(peticion("/api/carrito", Map.of()).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        Map<String, String> yo = new HashMap<>();
        r.headers().allValues("set-cookie").forEach(c -> {
            String par = c.split(";", 2)[0];
            yo.put(par.substring(0, par.indexOf('=')), par.substring(par.indexOf('=') + 1));
        });
        hashVisitante = CookieCarrito.hash(yo.get("CARRITO"));
        assertThat(post("/api/carrito/lineas", "{\"libroId\":2,\"cantidad\":1}", yo)).isEqualTo(200);

        String credenciales = "{\"usuario\":\"" + USUARIO + "\",\"contrasena\":\"contrasena-de-prueba-004\"}";
        CountDownLatch salida = new CountDownLatch(1);
        List<Integer> estados = new ArrayList<>();
        try (ExecutorService hilos = Executors.newFixedThreadPool(PETICIONES)) {
            List<Future<Integer>> futuros = new ArrayList<>();
            for (int i = 0; i < PETICIONES; i++) {
                futuros.add(hilos.submit(() -> {
                    salida.await();
                    return post("/api/sesion", credenciales, yo);
                }));
            }
            salida.countDown();
            for (Future<Integer> f : futuros) {
                estados.add(f.get());
            }
        }

        assertThat(estados).containsOnly(200);
        assertThat(jdbc.queryForList("""
                select l.cantidad from linea_carrito l join carrito c on c.id = l.carrito_id
                where c.usuario_id = (select id from usuario where nombre_usuario = ?)""", Integer.class, USUARIO))
                .containsExactly(1);
        assertThat(jdbc.queryForObject("select count(*) from carrito where propietario_hash = ?", Long.class,
                hashVisitante)).isZero();
    }
}
