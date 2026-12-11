package bookstore.carrito;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Borra cada hora los carritos de visitante caducados que nadie ha vuelto a pedir (004, FR-003,
 * research R2). Los que sí se piden ya se descartan al acceder ({@link CarritoServicio}); los de cuenta
 * no caducan.
 */
@Component
class CaducidadCarritos {

    private static final Logger LOG = LoggerFactory.getLogger(CaducidadCarritos.class);

    private final CarritoRepositorio carritos;
    private final Duration caducidad;

    CaducidadCarritos(CarritoRepositorio carritos,
            @Value("${bookstore.carrito.caducidad-visitante:P30D}") Duration caducidad) {
        this.carritos = carritos;
        this.caducidad = caducidad;
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT5M")
    @Transactional
    public void borrarCaducados() {
        int borrados = carritos.borrarCaducados(Instant.now().minus(caducidad));
        if (borrados > 0) {
            LOG.info("Carritos de visitante caducados borrados: {}", borrados);
        }
    }
}
