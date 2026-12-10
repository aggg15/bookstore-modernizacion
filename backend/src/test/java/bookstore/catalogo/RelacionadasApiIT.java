package bookstore.catalogo;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** FR-006: comportamiento de la página de categoría del legacy (hinu3); no tiene RULE propia. */
class RelacionadasApiIT extends ApiCatalogoIT {

    @Test
    @DisplayName("FR-006 categorías relacionadas, dirigidas y por nombre")
    void relacionadas() throws Exception {
        mvc.perform(get("/api/catalogo/categorias/9"))
                .andExpect(jsonPath("$.relacionadas[*].nombre").value(contains(
                        "Architecture", "Graphic Design", "History")));
        mvc.perform(get("/api/catalogo/categorias/4"))
                .andExpect(jsonPath("$.relacionadas[*].nombre").value(contains(
                        "Literature & Fiction", "Mystery & Thrillers", "Romance")));
        mvc.perform(get("/api/catalogo/categorias/1"))
                .andExpect(jsonPath("$.relacionadas", hasSize(0)));
    }
}
