package bookstore.catalogo;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContratoOpenApiIT extends ApiCatalogoIT {

    @Test
    @DisplayName("Contrato: /v3/api-docs expone las operaciones de lectura de 001 y 002 (catalogo y ficha-libro)")
    void operacionesDelContrato() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths..get.operationId").value(hasItems(
                        "listarCategorias", "obtenerCategoria", "listarLibrosDeCategoria",
                        "listarDestacados", "buscarLibros",
                        // 002 (contracts/ficha-libro.openapi.yaml).
                        "obtenerFichaLibro", "listarComentarios", "listarResenas")));
    }

    @Test
    @DisplayName("Contrato: /v3/api-docs expone crearComentario y valorarLibro de 002 (historia 3)")
    void escriturasDeLaFicha() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/catalogo/libros/{libroId}/comentarios'].post.operationId")
                        .value("crearComentario"))
                .andExpect(jsonPath("$.paths['/api/catalogo/libros/{libroId}/valoracion'].put.operationId")
                        .value("valorarLibro"));
    }
}
