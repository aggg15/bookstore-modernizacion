package bookstore.catalogo.ficha;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Historias 1 y 2 de 002: ficha, importes, comentarios y reseñas (T008, T009, T019). */
class FichaLibroApiIT extends FichaApiIT {

    @Test
    @DisplayName("RULE-013 los 60 libros devuelven un ISBN de 10 caracteres sin espacios")
    void isbnDeDiez() throws Exception {
        List<Long> ids = jdbc.queryForList("select id from libro order by id", Long.class);
        assertThat(ids).hasSize(60);
        for (long id : ids) {
            String cuerpo = mvc.perform(get("/api/catalogo/libros/{id}", id))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String isbn = JsonPath.read(cuerpo, "$.isbn");
            assertThat(isbn).as("libro %d", id).hasSize(10).doesNotContainAnyWhitespaces();
        }
        mvc.perform(get("/api/catalogo/libros/1")).andExpect(jsonPath("$.isbn").value("1592531938"));
    }

    @Test
    @DisplayName("RULE-001 la ficha del libro 1 trae los importes calculados en el servidor")
    void importesDelLibro1() throws Exception {
        mvc.perform(get("/api/catalogo/libros/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importes.precioLista").value("30.00"))
                .andExpect(jsonPath("$.importes.descuento").value("11.10"))
                .andExpect(jsonPath("$.importes.precioVenta").value("26.67"))
                .andExpect(jsonPath("$.importes.ahorro").value("3.33"))
                .andExpect(jsonPath("$.importes.moneda").value("EUR"));
        mvc.perform(get("/api/catalogo/libros/2"))
                .andExpect(jsonPath("$.importes.precioVenta").value("63.08"))
                .andExpect(jsonPath("$.importes.descuento").value("56.50"));
    }

    @Test
    @DisplayName("FR-001 la ficha trae los datos del libro, la categoría y los autores por nombre")
    void datosDeLaFicha() throws Exception {
        Long categoria = jdbc.queryForObject("select categoria_id from libro where id = 1", Long.class);
        String nombre = jdbc.queryForObject("select nombre from categoria where id = ?", String.class, categoria);
        List<String> autores = jdbc.queryForList("""
                select a.nombre from autor a join libro_autor la on la.autor_id = a.id
                where la.libro_id = 1 order by a.nombre collate "C", a.id""", String.class);
        mvc.perform(get("/api/catalogo/libros/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.titulo").value(
                        "Materials, Structures, and Standards : All the Details Architects Need to Know But Can Never Find"))
                .andExpect(jsonPath("$.descripcion").value(containsString("architectural standards")))
                .andExpect(jsonPath("$.categoria.id").value(categoria))
                .andExpect(jsonPath("$.categoria.nombre").value(nombre))
                .andExpect(jsonPath("$.autores[*].nombre").value(contains(autores.toArray())))
                .andExpect(jsonPath("$.portada").value("/imagenes/libros/1.jpg"))
                .andExpect(jsonPath("$.valoracion.media").isEmpty())
                .andExpect(jsonPath("$.valoracion.votos").value(0));
    }

    @Test
    @DisplayName("FR-001 un libro sin categoría devuelve categoria null")
    void sinCategoria() throws Exception {
        long id = crearLibro("9999999990");
        mvc.perform(get("/api/catalogo/libros/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").isEmpty())
                .andExpect(jsonPath("$.autores", hasSize(0)))
                .andExpect(jsonPath("$.importes.ahorro").value("0.00"));
    }

    @Test
    @DisplayName("FR-006 libro inexistente → 404 y id no numérico → 400, en problem+json sin trazas")
    void errores() throws Exception {
        mvc.perform(get("/api/catalogo/libros/99999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Libro no encontrado"))
                .andExpect(jsonPath("$.trace").doesNotExist());
        mvc.perform(get("/api/catalogo/libros/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores[0].campo").value("libroId"))
                .andExpect(content().string(not(containsString("Exception"))));
        mvc.perform(get("/api/catalogo/libros/99999/comentarios")).andExpect(status().isNotFound());
        mvc.perform(get("/api/catalogo/libros/99999/resenas")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("RULE-008 recuentos de comentarios y reseñas: 88 y 60 en los 60 libros migrados")
    void recuentos() throws Exception {
        long comentarios = 0;
        long resenas = 0;
        for (long id : jdbc.queryForList("select id from libro order by id", Long.class)) {
            String cuerpo = mvc.perform(get("/api/catalogo/libros/{id}", id)).andReturn().getResponse().getContentAsString();
            comentarios += ((Number) JsonPath.read(cuerpo, "$.numComentarios")).longValue();
            resenas += ((Number) JsonPath.read(cuerpo, "$.numResenas")).longValue();
        }
        assertThat(comentarios).isEqualTo(88);
        assertThat(resenas).isEqualTo(60);
    }

    @Test
    @DisplayName("RULE-008 un libro con 3 comentarios y sin reseñas da 3 y 0 (escenario 2.1)")
    void tresComentariosSinResenas() throws Exception {
        long id = crearLibro("9999999991");
        comentar(id, "Primero", 1);
        comentar(id, "Segundo", 2);
        comentar(id, "Tercero", 3);
        mvc.perform(get("/api/catalogo/libros/{id}", id))
                .andExpect(jsonPath("$.numComentarios").value(3))
                .andExpect(jsonPath("$.numResenas").value(0));
        mvc.perform(get("/api/catalogo/libros/{id}/resenas", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(0))
                .andExpect(jsonPath("$.elementos", hasSize(0)));
    }

    @Test
    @DisplayName("RULE-030 RULE-031 comentarios del más antiguo al más reciente, 10 por página")
    void comentariosPaginados() throws Exception {
        long id = crearLibro("9999999992");
        for (int i = 12; i >= 1; i--) {
            comentar(id, "Comentario " + i, i);
        }
        mvc.perform(get("/api/catalogo/libros/{id}/comentarios", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamano").value(10))
                .andExpect(jsonPath("$.totalElementos").value(12))
                .andExpect(jsonPath("$.totalPaginas").value(2))
                .andExpect(jsonPath("$.elementos", hasSize(10)))
                .andExpect(jsonPath("$.elementos[0].texto").value("Comentario 1"))
                .andExpect(jsonPath("$.elementos[9].texto").value("Comentario 10"))
                .andExpect(jsonPath("$.elementos[0].creadoEn").value("2026-12-01T10:01:00Z"));
        mvc.perform(get("/api/catalogo/libros/{id}/comentarios", id).param("pagina", "1"))
                .andExpect(jsonPath("$.elementos[*].texto").value(contains("Comentario 11", "Comentario 12")));
    }

    @Test
    @DisplayName("RULE-030 RULE-031 reseñas de la más reciente a la más antigua, 5 por página")
    void resenasPaginadas() throws Exception {
        long id = crearLibro("9999999993");
        for (int dia = 1; dia <= 7; dia++) {
            resenar(id, "Reseña " + dia, dia);
        }
        mvc.perform(get("/api/catalogo/libros/{id}/resenas", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamano").value(5))
                .andExpect(jsonPath("$.totalElementos").value(7))
                .andExpect(jsonPath("$.elementos[*].texto").value(contains(
                        "Reseña 7", "Reseña 6", "Reseña 5", "Reseña 4", "Reseña 3")))
                .andExpect(jsonPath("$.elementos[0].revisor").value("Revisor"));
        mvc.perform(get("/api/catalogo/libros/{id}/resenas", id).param("pagina", "1"))
                .andExpect(jsonPath("$.elementos[*].texto").value(contains("Reseña 2", "Reseña 1")));
    }

    @Test
    @DisplayName("FR-012 el libro 11 muestra sus comentarios migrados y su reseña")
    void libroOnce() throws Exception {
        long comentarios = jdbc.queryForObject("select count(*) from comentario where libro_id = 11", Long.class);
        mvc.perform(get("/api/catalogo/libros/11/comentarios"))
                .andExpect(jsonPath("$.totalElementos").value(comentarios))
                .andExpect(jsonPath("$.elementos", hasSize((int) comentarios)));
        mvc.perform(get("/api/catalogo/libros/11/resenas"))
                .andExpect(jsonPath("$.totalElementos").value(1));
    }

    @Test
    @DisplayName("FR-017 página o tamaño no válidos → 400 con el campo")
    void paginacionNoValida() throws Exception {
        mvc.perform(get("/api/catalogo/libros/1/comentarios").param("pagina", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("pagina"));
        mvc.perform(get("/api/catalogo/libros/1/resenas").param("tamano", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("tamano"));
    }
}
