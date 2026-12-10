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

class CategoriasApiIT extends ApiCatalogoIT {

    @Test
    @DisplayName("RULE-031 árbol de categorías por nombre en cada nivel")
    void arbol() throws Exception {
        mvc.perform(get("/api/catalogo/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre").value(contains(
                        "Arts & Entertainment", "Business & Technology", "Fiction", "Nonfiction")))
                .andExpect(jsonPath("$[0].subcategorias[*].nombre").value(contains(
                        "Architecture", "Art", "Graphic Design")))
                .andExpect(jsonPath("$[0].subcategorias[1].id").value(9));
    }

    @Test
    @DisplayName("RULE-031 libros de «Art» por título")
    void librosDeArt() throws Exception {
        mvc.perform(get("/api/catalogo/categorias/9/libros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamano").value(20))
                .andExpect(jsonPath("$.totalElementos").value(6))
                .andExpect(jsonPath("$.totalPaginas").value(1))
                .andExpect(jsonPath("$.elementos[*].titulo").value(contains(
                        "Collage Unleashed",
                        "Graphic Artists Guild Handbook : Pricing & Ethical Guidelines",
                        "Persepolis 2: The Story of a Return",
                        "Picasso & Lump: A Dachshund's Odyssey",
                        "The Creative License : Giving Yourself Permission to be the Artist You Truly Are",
                        "The Lost Painting: The Quest for a Caravaggio Masterpiece")));
    }

    @Test
    @DisplayName("RULE-007 una raíz muestra los libros de sus subcategorías")
    void raizConLibrosDeSusSubcategorias() throws Exception {
        mvc.perform(get("/api/catalogo/categorias/1/libros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(18))
                .andExpect(jsonPath("$.elementos", hasSize(18)));
    }

    @Test
    @DisplayName("FR-005 cada libro del listado lleva autores, precio y miniatura")
    void resumenDeLibro() throws Exception {
        mvc.perform(get("/api/catalogo/categorias/9/libros"))
                .andExpect(jsonPath("$.elementos[0].id").value(22))
                .andExpect(jsonPath("$.elementos[0].autores[0].id").value(31))
                .andExpect(jsonPath("$.elementos[0].autores[0].nombre").value("Traci Bautista"))
                .andExpect(jsonPath("$.elementos[0].precioVenta").value("25.22"))
                .andExpect(jsonPath("$.elementos[0].moneda").value("EUR"))
                .andExpect(jsonPath("$.elementos[0].miniatura").value("/imagenes/libros/22-mini.jpg"));
    }

    @Test
    @DisplayName("FR-004 detalle de una subcategoría con su padre")
    void detalle() throws Exception {
        mvc.perform(get("/api/catalogo/categorias/9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Art"))
                .andExpect(jsonPath("$.padre.id").value(1))
                .andExpect(jsonPath("$.padre.nombre").value("Arts & Entertainment"))
                .andExpect(jsonPath("$.subcategorias", hasSize(0)));
        mvc.perform(get("/api/catalogo/categorias/1"))
                .andExpect(jsonPath("$.padre").isEmpty())
                .andExpect(jsonPath("$.subcategorias[*].nombre").value(contains(
                        "Architecture", "Art", "Graphic Design")));
    }

    @Test
    @DisplayName("FR-017 categoría inexistente → 404 problem+json")
    void categoriaInexistente() throws Exception {
        mvc.perform(get("/api/catalogo/categorias/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Categoría no encontrada"));
        mvc.perform(get("/api/catalogo/categorias/99/libros"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("FR-017 parámetros no válidos → 400 problem+json con el campo")
    void parametrosNoValidos() throws Exception {
        mvc.perform(get("/api/catalogo/categorias/9/libros").param("pagina", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Parámetros no válidos"))
                .andExpect(jsonPath("$.errores[0].campo").value("pagina"));
        mvc.perform(get("/api/catalogo/categorias/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("categoriaId"));
    }

    @Test
    @DisplayName("FR-003 una raíz sin subcategorías ni libros devuelve una página vacía")
    void raizVacia() throws Exception {
        long id = crearCategoria("Vacía", null);
        mvc.perform(get("/api/catalogo/categorias/{id}/libros", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(0))
                .andExpect(jsonPath("$.elementos", hasSize(0)));
    }

    @Test
    @DisplayName("RULE-030 libros de una categoría en páginas de 20")
    void paginasDe20() throws Exception {
        long sub = crearCategoria("Prueba de paginación", 1L);
        for (int i = 0; i < 25; i++) {
            crearLibro("PAG%07d".formatted(i), "Libro %02d".formatted(i), sub, false);
        }
        mvc.perform(get("/api/catalogo/categorias/{id}/libros", sub))
                .andExpect(jsonPath("$.totalElementos").value(25))
                .andExpect(jsonPath("$.totalPaginas").value(2))
                .andExpect(jsonPath("$.elementos", hasSize(20)))
                .andExpect(jsonPath("$.elementos[0].titulo").value("Libro 00"));
        mvc.perform(get("/api/catalogo/categorias/{id}/libros", sub).param("pagina", "1"))
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.elementos", hasSize(5)))
                .andExpect(jsonPath("$.elementos[0].titulo").value("Libro 20"));
        mvc.perform(get("/api/catalogo/categorias/{id}/libros", sub).param("pagina", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos", hasSize(0)));
    }
}
