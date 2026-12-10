package bookstore.carrito;

import bookstore.carrito.api.CarritoVista;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Combina el carrito de visitante con el de la cuenta al iniciar sesión (004, FR-006, FR-007, D14,
 * research R6). Todo en una transacción y bloqueando siempre primero la cuenta y después el visitante:
 * dos inicios de sesión a la vez no se bloquean entre sí, y el segundo ya no encuentra nada que sumar.
 */
@Service
@Transactional
class CombinacionCarritos {

    record Resultado(CarritoVista carrito, List<String> avisos) {}

    private final CarritoRepositorio carritos;
    private final CarritoServicio servicio;
    private final EntityManager em;

    CombinacionCarritos(CarritoRepositorio carritos, CarritoServicio servicio, EntityManager em) {
        this.carritos = carritos;
        this.servicio = servicio;
        this.em = em;
    }

    Resultado combinar(Optional<String> hashVisitante, long usuarioId) {
        Propietario cuenta = new Propietario.Cuenta(usuarioId);
        carritos.crearSiNoExiste(cuenta);
        Carrito destino = carritos.bloquear(cuenta).orElseThrow();
        List<String> avisos = new ArrayList<>();
        if (hashVisitante.isPresent()) {
            Propietario visitante = new Propietario.Visitante(hashVisitante.get());
            servicio.descartarSiCaducado(visitante);
            carritos.bloquear(visitante).ifPresent(origen -> {
                origen.getLineas().forEach(linea -> pasar(linea, destino, avisos));
                em.remove(origen);
                destino.tocar();
            });
        }
        em.flush();
        return new Resultado(CarritoServicio.vista(destino), avisos);
    }

    /**
     * Pasa una línea del visitante a la cuenta. Si el libro ya está, suma las cantidades con el importe
     * de la cuenta (RULE-020), hasta 99; si no, la añade detrás, si cabe (50 libros). Lo que no cabe se
     * anota en los avisos y nunca se toca una línea de la cuenta más allá de sumar (FR-007).
     */
    private static void pasar(LineaCarrito linea, Carrito destino, List<String> avisos) {
        Optional<LineaCarrito> existente = destino.lineaDelLibro(linea.getLibroId());
        if (existente.isPresent()) {
            LineaCarrito l = existente.get();
            int suma = l.getCantidad() + linea.getCantidad();
            if (suma > CarritoServicio.CANTIDAD_MAXIMA) {
                avisos.add("Del libro «%s» solo caben %d unidades: no se han pasado %d.".formatted(
                        l.getTitulo(), CarritoServicio.CANTIDAD_MAXIMA, suma - CarritoServicio.CANTIDAD_MAXIMA));
                suma = CarritoServicio.CANTIDAD_MAXIMA;
            }
            l.setCantidad(suma);
        } else if (destino.getLineas().size() >= CarritoServicio.LINEAS_MAXIMAS) {
            avisos.add("El libro «%s» no se ha pasado: el carrito admite como máximo %d libros distintos.".formatted(
                    linea.getTitulo(), CarritoServicio.LINEAS_MAXIMAS));
        } else {
            destino.anadir(new LineaCarrito(destino, linea.getLibroId(), linea.getTitulo(), linea.getMiniatura(),
                    linea.getImporteUnitario(), linea.getCantidad()));
        }
    }
}
