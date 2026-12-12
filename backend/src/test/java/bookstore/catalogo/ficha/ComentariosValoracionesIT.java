package bookstore.catalogo.ficha;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 002 · historia 3 (T025): comentar y valorar con la sesión de 004 (FR-016 a FR-021). */
@DisplayName("002 · US3 · comentar y valorar")
class ComentariosValoracionesIT extends FichaApiIT {

    private long comentariosDel(long libroId) {
        return contar("select count(*) from comentario where libro_id = ?", libroId);
    }

    @Test
    @DisplayName("RULE-012 «Muy útil» se publica con la fecha del servidor, el autor guardado y el recuento +1")
    void comentar() throws Exception {
        Cookie s = sesion("cliente1");
        long antes = comentariosDel(4);
        Instant inicio = Instant.now().minus(1, ChronoUnit.MINUTES);

        publicarComentario(4, "{\"texto\":\"Muy útil\",\"creadoEn\":\"2000-01-01T00:00:00Z\"}", s)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.texto").value("Muy útil"))
                // El autor no se publica (FR-018).
                .andExpect(jsonPath("$.autor").doesNotExist());

        assertThat(comentariosDel(4)).isEqualTo(antes + 1);
        var fila = jdbc.queryForMap("""
                select c.creado_en > ? as fecha_del_servidor, u.nombre_usuario
                from comentario c join usuario u on u.id = c.autor_id
                where c.libro_id = 4 and c.texto = 'Muy útil'""", java.sql.Timestamp.from(inicio));
        assertThat(fila.get("nombre_usuario")).isEqualTo("cliente1");
        // La fecha la pone el servidor: la enviada (2000-01-01) se ignora.
        assertThat(fila.get("fecha_del_servidor")).isEqualTo(true);
        mvc.perform(get("/api/catalogo/libros/4")).andExpect(jsonPath("$.numComentarios").value(antes + 1));
    }

    @Test
    @DisplayName("RULE-012 un comentario vacío o de más de 10.000 caracteres se rechaza y no se guarda")
    void comentarioNoValido() throws Exception {
        Cookie s = sesion("cliente1");
        long antes = comentariosDel(4);
        publicarComentario(4, "{\"texto\":\"\"}", s).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("texto"));
        publicarComentario(4, "{\"texto\":\"   \"}", s).andExpect(status().isBadRequest());
        publicarComentario(4, "{}", s).andExpect(status().isBadRequest());
        publicarComentario(4, "{\"texto\":\"" + "a".repeat(10_001) + "\"}", s).andExpect(status().isBadRequest());
        assertThat(comentariosDel(4)).isEqualTo(antes);
        // 10.000 justos sí.
        publicarComentario(4, "{\"texto\":\"" + "a".repeat(10_000) + "\"}", s).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("RULE-011 una valoración de 0 o de 9 se rechaza")
    void valorFueraDeRango() throws Exception {
        Cookie s = sesion("cliente1");
        valorar(4, "0", s).andExpect(status().isBadRequest());
        valorar(4, "9", s).andExpect(status().isBadRequest());
        valorar(4, "4.5", s).andExpect(status().isBadRequest());
        valorar(4, "null", s).andExpect(status().isBadRequest());
        assertThat(contar("select count(*) from valoracion where libro_id = 4")).isZero();
    }

    @Test
    @DisplayName("RULE-006 sin valoraciones, un voto de 4 deja la media en 4.0")
    void primerVoto() throws Exception {
        valorar(4, "4", sesion("cliente1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.media").value("4.0")).andExpect(jsonPath("$.votos").value(1));
    }

    @Test
    @DisplayName("RULE-006 votos 4 y 1 de dos usuarios dan una media de 2.5 con 2 votos")
    void mediaDeDosUsuarios() throws Exception {
        valorar(4, "4", sesion("cliente1")).andExpect(status().isOk());
        valorar(4, "1", sesion("cliente2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.media").value("2.5")).andExpect(jsonPath("$.votos").value(2));
        mvc.perform(get("/api/catalogo/libros/4"))
                .andExpect(jsonPath("$.valoracion.media").value("2.5"))
                .andExpect(jsonPath("$.valoracion.votos").value(2));
    }

    @Test
    @DisplayName("RULE-006 el mismo usuario vota 4 y luego 2: un solo voto y media 2.0")
    void votoSustituido() throws Exception {
        Cookie s = sesion("cliente1");
        valorar(4, "4", s).andExpect(status().isOk());
        valorar(4, "2", s).andExpect(status().isOk())
                .andExpect(jsonPath("$.media").value("2.0")).andExpect(jsonPath("$.votos").value(1));
    }

    @Test
    @DisplayName("FR-016 comentar o valorar un libro que no existe da 404 y no guarda nada")
    void libroInexistente() throws Exception {
        Cookie s = sesion("cliente1");
        publicarComentario(999_999, "{\"texto\":\"Muy útil\"}", s).andExpect(status().isNotFound());
        valorar(999_999, "4", s).andExpect(status().isNotFound());
    }
}
