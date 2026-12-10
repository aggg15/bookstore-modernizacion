package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/** US2 de 004: al iniciar sesión, el carrito de visitante se combina con el de la cuenta (FR-006, FR-007, D14). */
@DisplayName("004 · US2 · combinar el carrito al iniciar sesión")
class CombinacionCarritosIT extends ApiCarritoIT {

    /** Deja en el carrito de la cuenta lo indicado, iniciando sesión en un navegador aparte. */
    private void cuentaCon(String usuario, long libroId, int cantidad) throws Exception {
        anadir(sesion(usuario), libroId, cantidad).andExpect(status().isOk());
    }

    @Test
    @DisplayName("RULE-019 al iniciar sesión el carrito de visitante se combina con el de la cuenta (116,42 €)")
    void combina() throws Exception {
        cuentaCon("cliente1", 1, 2);
        Cookie v = visitante();
        anadir(v, 2, 1).andExpect(status().isOk());

        iniciarSesion("cliente1", CONTRASENA, v).andExpect(status().isOk())
                .andExpect(jsonPath("$.carrito.lineas", hasSize(2)))
                // Las de la cuenta primero; las del visitante detrás, en su orden de alta (FR-006).
                .andExpect(jsonPath("$.carrito.lineas[0].libroId").value(1))
                .andExpect(jsonPath("$.carrito.lineas[0].cantidad").value(2))
                .andExpect(jsonPath("$.carrito.lineas[1].libroId").value(2))
                .andExpect(jsonPath("$.carrito.lineas[1].cantidad").value(1))
                .andExpect(jsonPath("$.carrito.total").value("116.42"))
                .andExpect(jsonPath("$.avisos", hasSize(0)))
                // La cookie CARRITO se caduca: el navegador usa ya el carrito de la cuenta.
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(allOf(startsWith("CARRITO=;"), containsString("Max-Age=0")))));
    }

    @Test
    @DisplayName("RULE-019 RULE-020 el mismo libro en los dos suma las cantidades con el importe de la cuenta (133,35 €)")
    void mismoLibro() throws Exception {
        cuentaCon("cliente1", 1, 3);
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk());
        // El visitante tenía otro importe congelado: manda el de la cuenta.
        jdbc.update("update linea_carrito set importe_unitario = 30.00 where id = ?", linea(v, 1));

        iniciarSesion("cliente1", CONTRASENA, v).andExpect(status().isOk())
                .andExpect(jsonPath("$.carrito.lineas", hasSize(1)))
                .andExpect(jsonPath("$.carrito.lineas[0].cantidad").value(5))
                .andExpect(jsonPath("$.carrito.lineas[0].importeUnitario").value("26.67"))
                .andExpect(jsonPath("$.carrito.total").value("133.35"));
    }

    @Test
    @DisplayName("RULE-019 sin carrito de visitante se ve el de la cuenta sin cambios")
    void sinVisitante() throws Exception {
        cuentaCon("cliente1", 1, 2);
        iniciarSesion("cliente1", CONTRASENA).andExpect(status().isOk())
                .andExpect(jsonPath("$.carrito.lineas", hasSize(1)))
                .andExpect(jsonPath("$.carrito.total").value("53.34"));
    }

    @Test
    @DisplayName("RULE-019 sin carrito de cuenta, el de visitante pasa tal cual")
    void sinCuenta() throws Exception {
        Cookie v = visitante();
        anadir(v, 2, 1).andExpect(status().isOk());
        anadir(v, 1, 2).andExpect(status().isOk());
        iniciarSesion("cliente2", CONTRASENA, v).andExpect(status().isOk())
                .andExpect(jsonPath("$.carrito.lineas[0].libroId").value(2))
                .andExpect(jsonPath("$.carrito.lineas[1].libroId").value(1))
                .andExpect(jsonPath("$.carrito.total").value("116.42"));
    }

    @Test
    @DisplayName("FR-007 por encima de 99 unidades se queda en 99 y se avisa de las que no caben")
    void limiteDeUnidades() throws Exception {
        cuentaCon("cliente1", 1, 98);
        Cookie v = visitante();
        anadir(v, 1, 5).andExpect(status().isOk());
        iniciarSesion("cliente1", CONTRASENA, v).andExpect(status().isOk())
                .andExpect(jsonPath("$.carrito.lineas[0].cantidad").value(99))
                .andExpect(jsonPath("$.avisos", hasSize(1)))
                .andExpect(jsonPath("$.avisos[0]", containsString("99 unidades")))
                .andExpect(jsonPath("$.avisos[0]", containsString("4")));
    }

    @Test
    @DisplayName("FR-007 por encima de 50 libros se avisa y no se pierde ninguna línea de la cuenta")
    void limiteDeLineas() throws Exception {
        cuentaCon("cliente1", 1, 1);
        long carrito = jdbc.queryForObject("select id from carrito where usuario_id = ?", Long.class, usuarioId("cliente1"));
        jdbc.update("""
                insert into linea_carrito (carrito_id, libro_id, titulo, importe_unitario, cantidad)
                select ?, id, titulo, 1.00, 1 from libro where id between 2 and 50""", carrito);
        Cookie v = visitante();
        anadir(v, 51, 1).andExpect(status().isOk());
        anadir(v, 1, 1).andExpect(status().isOk());

        iniciarSesion("cliente1", CONTRASENA, v).andExpect(status().isOk())
                .andExpect(jsonPath("$.carrito.lineas", hasSize(50)))
                .andExpect(jsonPath("$.carrito.lineas[0].cantidad").value(2))
                .andExpect(jsonPath("$.avisos", hasSize(1)))
                .andExpect(jsonPath("$.avisos[0]", containsString("50 libros distintos")));
    }

    @Test
    @DisplayName("RULE-019 después de combinar, el carrito de visitante ya no existe")
    void visitanteBorrado() throws Exception {
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk());
        iniciarSesion("cliente1", CONTRASENA, v).andExpect(status().isOk());
        assertThat(carritosDeVisitante(v)).isZero();
        // La cookie antigua, sin sesión, ya no lleva a ningún carrito.
        ver(v).andExpect(jsonPath("$.lineas", hasSize(0)));
    }

    @Test
    @DisplayName("RULE-019 un intento fallido no combina nada")
    void falloNoCombina() throws Exception {
        Cookie v = visitante();
        anadir(v, 1, 2).andExpect(status().isOk());
        iniciarSesion("cliente1", "no-es-esta", v).andExpect(status().isUnauthorized());
        ver(v).andExpect(jsonPath("$.lineas", hasSize(1)));
        assertThat(jdbc.queryForObject("select count(*) from carrito where usuario_id = ?", Long.class,
                usuarioId("cliente1"))).isZero();
    }
}
