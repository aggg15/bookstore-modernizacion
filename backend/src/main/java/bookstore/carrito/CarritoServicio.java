package bookstore.carrito;

import bookstore.carrito.api.CarritoVista;
import bookstore.carrito.api.LineaVista;
import bookstore.catalogo.api.CatalogoConsultas;
import bookstore.catalogo.api.LibroParaCarrito;
import bookstore.comun.errores.Conflicto;
import bookstore.comun.errores.RecursoNoEncontrado;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas del carrito (RULE-019 a RULE-022, FR-001 a FR-016). Cada cambio bloquea la fila del carrito y
 * parte de lo guardado, así que dos peticiones a la vez no se pisan (research.md R4).
 */
@Service
@Transactional
class CarritoServicio {

    static final int CANTIDAD_MAXIMA = 99;
    static final int LINEAS_MAXIMAS = 50;
    private static final CarritoVista.Limites LIMITES = new CarritoVista.Limites(CANTIDAD_MAXIMA, LINEAS_MAXIMAS);

    private final CarritoRepositorio carritos;
    private final CatalogoConsultas catalogo;
    private final EntityManager em;
    private final Duration caducidad;

    CarritoServicio(CarritoRepositorio carritos, CatalogoConsultas catalogo, EntityManager em,
            @Value("${bookstore.carrito.caducidad-visitante:P30D}") Duration caducidad) {
        this.carritos = carritos;
        this.catalogo = catalogo;
        this.em = em;
        this.caducidad = caducidad;
    }

    /**
     * Un carrito de visitante sin cambios durante el plazo de caducidad se borra y se trata como
     * inexistente (004, FR-003, research R2). Los de cuenta no caducan.
     */
    void descartarSiCaducado(Propietario propietario) {
        if (propietario instanceof Propietario.Visitante v) {
            carritos.borrarSiCaducado(v.hash(), Instant.now().minus(caducidad));
        }
    }

    /** El carrito del propietario, o uno vacío con total 0.00 si aún no tiene (RULE-005). */
    CarritoVista obtener(Propietario propietario) {
        descartarSiCaducado(propietario);
        return carritos.buscar(propietario).map(CarritoServicio::vista).orElseGet(() -> vista(List.of()));
    }

    /**
     * Añade {@code cantidad} unidades del libro. Si ya está, suma a su línea, que conserva su importe
     * (FR-005, RULE-020); si no, crea la línea con el precio de venta actual (FR-004, D06).
     */
    CarritoVista anadir(Propietario propietario, long libroId, int cantidad) {
        LibroParaCarrito libro = catalogo.libroParaCarrito(libroId)
                .orElseThrow(() -> new RecursoNoEncontrado("Libro no encontrado", "No existe el libro " + libroId + "."));
        descartarSiCaducado(propietario);
        carritos.crearSiNoExiste(propietario);
        Carrito carrito = bloquear(propietario);
        carrito.lineaDelLibro(libroId).ifPresentOrElse(
                linea -> linea.setCantidad(sinPasarDelMaximo(linea.getCantidad() + cantidad)),
                () -> {
                    if (carrito.getLineas().size() >= LINEAS_MAXIMAS) {
                        throw new Conflicto("Carrito lleno",
                                "El carrito admite como máximo " + LINEAS_MAXIMAS + " libros distintos.");
                    }
                    carrito.anadir(new LineaCarrito(carrito, libro.id(), libro.titulo(), libro.miniatura(),
                            libro.precioVenta(), cantidad));
                });
        carrito.tocar();
        em.flush();
        return vista(carrito);
    }

    /** «+»: suma 1 a la cantidad guardada, como mucho 99 (RULE-021). */
    CarritoVista incrementar(Propietario propietario, long lineaId) {
        return cambiar(propietario, lineaId, linea -> linea.setCantidad(sinPasarDelMaximo(linea.getCantidad() + 1)));
    }

    /** «−»: resta 1 a la cantidad guardada; si era 1, quita la línea (RULE-021). */
    CarritoVista decrementar(Propietario propietario, long lineaId) {
        Carrito carrito = bloquear(propietario);
        LineaCarrito linea = carrito.linea(lineaId).orElseThrow(CarritoServicio::lineaNoEncontrada);
        if (linea.getCantidad() == 1) {
            carrito.quitar(linea);
        } else {
            linea.setCantidad(linea.getCantidad() - 1);
        }
        carrito.tocar();
        em.flush();
        return vista(carrito);
    }

    /** Fija la cantidad, ya validada entre 1 y 99 (FR-011). */
    CarritoVista cambiarCantidad(Propietario propietario, long lineaId, int cantidad) {
        return cambiar(propietario, lineaId, linea -> linea.setCantidad(sinPasarDelMaximo(cantidad)));
    }

    /** Quita la línea; el carrito sigue existiendo aunque quede vacío (FR-012). */
    CarritoVista quitar(Propietario propietario, long lineaId) {
        Carrito carrito = bloquear(propietario);
        carrito.quitar(carrito.linea(lineaId).orElseThrow(CarritoServicio::lineaNoEncontrada));
        carrito.tocar();
        em.flush();
        return vista(carrito);
    }

    /** Aplica un cambio a una línea del carrito del propietario, con la fila del carrito bloqueada. */
    private CarritoVista cambiar(Propietario propietario, long lineaId, Consumer<LineaCarrito> cambio) {
        Carrito carrito = bloquear(propietario);
        cambio.accept(carrito.linea(lineaId).orElseThrow(CarritoServicio::lineaNoEncontrada));
        carrito.tocar();
        em.flush();
        return vista(carrito);
    }

    /** Bloquea el carrito del propietario; si no tiene, ninguna línea es suya (RULE-022). */
    Carrito bloquear(Propietario propietario) {
        descartarSiCaducado(propietario);
        return carritos.bloquear(propietario).orElseThrow(CarritoServicio::lineaNoEncontrada);
    }

    static int sinPasarDelMaximo(int cantidad) {
        if (cantidad > CANTIDAD_MAXIMA) {
            throw new Conflicto("Cantidad máxima alcanzada",
                    "Una línea admite como máximo " + CANTIDAD_MAXIMA + " unidades.");
        }
        return cantidad;
    }

    /** Misma respuesta si la línea no existe o es de otro carrito (RULE-022, FR-015). */
    static RecursoNoEncontrado lineaNoEncontrada() {
        return new RecursoNoEncontrado("La línea ya no está en el carrito",
                "Vuelve a cargar el carrito para ver su estado actual.");
    }

    static CarritoVista vista(Carrito carrito) {
        return vista(carrito.getLineas());
    }

    private static CarritoVista vista(List<LineaCarrito> lineas) {
        List<CalculadoraImportesCarrito.Linea> importes = lineas.stream().map(LineaCarrito::importes).toList();
        List<LineaVista> vistas = lineas.stream().map(l -> new LineaVista(
                l.getId(), l.getLibroId(), l.getTitulo(), l.getMiniatura(),
                l.getImporteUnitario().toPlainString(), l.getCantidad(),
                CalculadoraImportesCarrito.importeLinea(l.getImporteUnitario(), l.getCantidad()).toPlainString()))
                .toList();
        return new CarritoVista(vistas, CalculadoraImportesCarrito.unidades(importes),
                CalculadoraImportesCarrito.total(importes).toPlainString(), "EUR", LIMITES);
    }
}
