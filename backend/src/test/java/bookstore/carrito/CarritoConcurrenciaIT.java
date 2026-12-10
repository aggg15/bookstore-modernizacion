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
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Peticiones HTTP reales y simultáneas contra el servidor, sin transacción de prueba: cada petición
 * confirma la suya, como en producción (research.md R4).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ContenedoresPrueba.class)
class CarritoConcurrenciaIT {

    private static final int PETICIONES = 10;

    @LocalServerPort int puerto;
    @Autowired JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();
    private final List<String> hashes = new ArrayList<>();

    @AfterEach
    void limpiar() {
        hashes.forEach(h -> jdbc.update("delete from carrito where propietario_hash = ?", h));
    }

    /** Un visitante con sus cookies CARRITO y XSRF-TOKEN, como las tendría el navegador. */
    private Map<String, String> visitante() throws Exception {
        HttpResponse<String> r = http.send(peticion("/api/carrito", Map.of()).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        Map<String, String> cookies = new HashMap<>();
        r.headers().allValues("set-cookie").forEach(c -> {
            String par = c.split(";", 2)[0];
            cookies.put(par.substring(0, par.indexOf('=')), par.substring(par.indexOf('=') + 1));
        });
        assertThat(cookies).containsKeys("CARRITO", "XSRF-TOKEN");
        hashes.add(CookieCarrito.hash(cookies.get("CARRITO")));
        return cookies;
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

    /** Lanza {@code n} veces la misma tarea a la vez y devuelve los códigos de estado. */
    private List<Integer> aLaVez(int n, Callable<Integer> tarea) throws Exception {
        CountDownLatch salida = new CountDownLatch(1);
        try (ExecutorService hilos = Executors.newFixedThreadPool(n)) {
            List<Future<Integer>> resultados = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                resultados.add(hilos.submit(() -> {
                    salida.await();
                    return tarea.call();
                }));
            }
            salida.countDown();
            List<Integer> estados = new ArrayList<>();
            for (Future<Integer> f : resultados) {
                estados.add(f.get());
            }
            return estados;
        }
    }

    @Test
    @DisplayName("RULE-019 diez altas simultáneas con la misma cookie crean un solo carrito")
    void unSoloCarrito() throws Exception {
        Map<String, String> yo = visitante();
        List<Integer> estados = aLaVez(PETICIONES, () -> post("/api/carrito/lineas", "{\"libroId\":1,\"cantidad\":1}", yo));
        assertThat(estados).containsOnly(200);
        String hash = CookieCarrito.hash(yo.get("CARRITO"));
        assertThat(jdbc.queryForObject("select count(*) from carrito where propietario_hash = ?", Long.class, hash))
                .isOne();
        assertThat(jdbc.queryForList("""
                select l.cantidad from linea_carrito l join carrito c on c.id = l.carrito_id
                where c.propietario_hash = ?""", Integer.class, hash)).containsExactly(PETICIONES);
    }

    @Test
    @DisplayName("RULE-021 dos «+» simultáneos suman 2 a la cantidad guardada")
    void dosMasALaVez() throws Exception {
        Map<String, String> yo = visitante();
        assertThat(post("/api/carrito/lineas", "{\"libroId\":1,\"cantidad\":3}", yo)).isEqualTo(200);
        String hash = CookieCarrito.hash(yo.get("CARRITO"));
        long linea = jdbc.queryForObject("""
                select l.id from linea_carrito l join carrito c on c.id = l.carrito_id
                where c.propietario_hash = ?""", Long.class, hash);
        List<Integer> estados = aLaVez(2, () -> post("/api/carrito/lineas/" + linea + "/incremento", "", yo));
        assertThat(estados).containsOnly(200);
        assertThat(jdbc.queryForObject("select cantidad from linea_carrito where id = ?", Integer.class, linea))
                .isEqualTo(5);
    }
}
