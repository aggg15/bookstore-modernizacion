package bookstore.carrito;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContratoSesionIT extends ApiCarritoIT {

    @Test
    @DisplayName("Contrato: /v3/api-docs expone las 3 operaciones de contracts/sesion.openapi.yaml (004)")
    void operacionesDelContrato() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/sesion'].get.operationId").value("obtenerSesion"))
                .andExpect(jsonPath("$.paths['/api/sesion'].post.operationId").value("iniciarSesion"))
                .andExpect(jsonPath("$.paths['/api/sesion'].delete.operationId").value("cerrarSesion"));
    }
}
