package bookstore.catalogo;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class BusquedaApiIT extends ApiCatalogoIT {

    @Test
    @DisplayName("RULE-027 busca en el título sin distinguir mayúsculas")
    void porTitulo() throws Exception {
        mvc.perform(get("/api/catalogo/libros").param("q", "CARAVAGGIO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.elementos[0].titulo")
                        .value("The Lost Painting: The Quest for a Caravaggio Masterpiece"));
    }

    @Test
    @DisplayName("RULE-027 busca en el ISBN")
    void porIsbn() throws Exception {
        mvc.perform(get("/api/catalogo/libros").param("q", "0471"))
                .andExpect(jsonPath("$.elementos[*].titulo").value(contains(
                        "Architectural Graphic Standards for Residential Construction")));
    }

    @Test
    @DisplayName("RULE-027 busca en los autores asociados")
    void porAutor() throws Exception {
        mvc.perform(get("/api/catalogo/libros").param("q", "mcmorrough"))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.elementos[0].id").value(1))
                .andExpect(jsonPath("$.elementos[0].precioVenta").value("26.67"));
    }

    @Test
    @DisplayName("RULE-027 % y _ son literales")
    void comodinesLiterales() throws Exception {
        mvc.perform(get("/api/catalogo/libros").param("q", "%"))
                .andExpect(jsonPath("$.totalElementos").value(0));
        mvc.perform(get("/api/catalogo/libros").param("q", "_"))
                .andExpect(jsonPath("$.totalElementos").value(0));
    }

    @Test
    @DisplayName("RULE-030 búsqueda vacía: 60 libros en 6 páginas de 10")
    void busquedaVacia() throws Exception {
        mvc.perform(get("/api/catalogo/libros").param("q", "   "))
                .andExpect(jsonPath("$.tamano").value(10))
                .andExpect(jsonPath("$.totalElementos").value(60))
                .andExpect(jsonPath("$.totalPaginas").value(6))
                .andExpect(jsonPath("$.elementos", hasSize(10)));
        mvc.perform(get("/api/catalogo/libros").param("q", "  caravaggio  "))
                .andExpect(jsonPath("$.totalElementos").value(1));
    }

    @Test
    @DisplayName("RULE-031 resultados por título")
    void porOrdenDeTitulo() throws Exception {
        String primeros = jdbc.queryForList(
                "select titulo from libro order by titulo collate \"C\", id limit 10", String.class)
                .toString();
        mvc.perform(get("/api/catalogo/libros"))
                .andExpect(jsonPath("$.elementos[*].titulo").value(org.hamcrest.Matchers.hasToString(primeros)));
        mvc.perform(get("/api/catalogo/libros"))
                .andExpect(jsonPath("$.elementos[0].titulo").value("1001 Books You Must Read Before You Die"));
    }

    @Test
    @DisplayName("FR-009 un texto de más de 100 caracteres → 400 con el campo q")
    void textoDemasiadoLargo() throws Exception {
        mvc.perform(get("/api/catalogo/libros").param("q", "a".repeat(101)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores[0].campo").value("q"));
    }

    @Test
    @DisplayName("FR-011 sin resultados: página vacía")
    void sinResultados() throws Exception {
        mvc.perform(get("/api/catalogo/libros").param("q", "zzzz-no-existe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(0))
                .andExpect(jsonPath("$.elementos", hasSize(0)));
    }

    @Test
    @DisplayName("FR-008 un libro sin categoría aparece en la búsqueda y en destacados, no en las categorías")
    void libroSinCategoria() throws Exception {
        crearLibro("SINCAT0001", "Zeta sin categoría", null, true);
        mvc.perform(get("/api/catalogo/libros").param("q", "Zeta sin"))
                .andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/api/catalogo/destacados"))
                .andExpect(jsonPath("$", hasSize(7)));
        for (long raiz : new long[] {1, 2, 4, 7}) {
            mvc.perform(get("/api/catalogo/categorias/{id}/libros", raiz))
                    .andExpect(jsonPath("$.elementos[?(@.titulo == 'Zeta sin categoría')]").isEmpty());
        }
    }
}
