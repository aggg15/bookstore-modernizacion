package bookstore.catalogo;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContratoOpenApiIT extends ApiCatalogoIT {

    @Test
    @DisplayName("Contrato: /v3/api-docs expone las 5 operaciones de contracts/catalogo.openapi.yaml")
    void operacionesDelContrato() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths..get.operationId").value(containsInAnyOrder(
                        "listarCategorias", "obtenerCategoria", "listarLibrosDeCategoria",
                        "listarDestacados", "buscarLibros")));
    }
}
