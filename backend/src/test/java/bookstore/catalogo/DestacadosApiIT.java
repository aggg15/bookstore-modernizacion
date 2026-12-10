package bookstore.catalogo;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DestacadosApiIT extends ApiCatalogoIT {

    @Test
    @DisplayName("RULE-028 destacados por título")
    void destacadosPorTitulo() throws Exception {
        mvc.perform(get("/api/catalogo/destacados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].titulo").value(contains(
                        "Agile Web Development with Rails : A Pragmatic Guide",
                        "An Affair with a House",
                        "Angels Fall",
                        "Collage Unleashed",
                        "In the Pink: Dorothy Draper: Americas Most Fabulous Decorator",
                        "The Adsense Code: What Google Never Told You About Making Money With Adsense")))
                .andExpect(jsonPath("$[3].precioVenta").value("25.22"))
                .andExpect(jsonPath("$[3].miniatura").value("/imagenes/libros/22-mini.jpg"));
    }

    @Test
    @DisplayName("RULE-028 sin destacados la lista está vacía")
    void sinDestacados() throws Exception {
        jdbc.update("update libro set destacado = false");
        mvc.perform(get("/api/catalogo/destacados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
