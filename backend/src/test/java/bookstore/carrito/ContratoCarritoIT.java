package bookstore.carrito;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContratoCarritoIT extends ApiCarritoIT {

    @Test
    @DisplayName("Contrato: /v3/api-docs expone las 6 operaciones de contracts/carrito.openapi.yaml")
    void operacionesDelContrato() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/carrito'].get.operationId").value("obtenerCarrito"))
                .andExpect(jsonPath("$.paths['/api/carrito/lineas'].post.operationId").value("anadirAlCarrito"))
                .andExpect(jsonPath("$.paths['/api/carrito/lineas/{lineaId}/incremento'].post.operationId")
                        .value("incrementarLinea"))
                .andExpect(jsonPath("$.paths['/api/carrito/lineas/{lineaId}/decremento'].post.operationId")
                        .value("decrementarLinea"))
                .andExpect(jsonPath("$.paths['/api/carrito/lineas/{lineaId}/cantidad'].put.operationId")
                        .value("cambiarCantidad"))
                .andExpect(jsonPath("$.paths['/api/carrito/lineas/{lineaId}'].delete.operationId")
                        .value("quitarLinea"));
    }
}
