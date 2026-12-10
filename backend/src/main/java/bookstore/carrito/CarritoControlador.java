package bookstore.carrito;

import bookstore.carrito.api.CarritoVista;
import bookstore.carrito.api.NuevaCantidad;
import bookstore.carrito.api.NuevaLinea;
import bookstore.comun.identidad.Sesiones;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API del carrito (contracts/carrito.openapi.yaml). Con sesión, el propietario es la cuenta (004,
 * research R5); si no, la cookie {@code CARRITO} (research.md R3 de 003): si no viene, se emite una nueva. Cada operación devuelve el carrito completo y sin
 * caché. Los nombres de los métodos son los {@code operationId} del contrato.
 */
@RestController
@RequestMapping("/api/carrito")
class CarritoControlador {

    private final CarritoServicio servicio;
    private final CookieCarrito cookie;
    private final Sesiones sesiones;

    CarritoControlador(CarritoServicio servicio, CookieCarrito cookie, Sesiones sesiones) {
        this.servicio = servicio;
        this.cookie = cookie;
        this.sesiones = sesiones;
    }

    @GetMapping
    ResponseEntity<CarritoVista> obtenerCarrito(HttpServletRequest peticion, HttpServletResponse respuesta) {
        return sinCache(servicio.obtener(propietario(peticion, respuesta)));
    }

    @PostMapping("/lineas")
    ResponseEntity<CarritoVista> anadirAlCarrito(@Valid @RequestBody NuevaLinea nueva,
            HttpServletRequest peticion, HttpServletResponse respuesta) {
        return cambiado(peticion, respuesta, servicio.anadir(propietario(peticion, respuesta), nueva.libroId(), nueva.cantidad()));
    }

    @PostMapping("/lineas/{lineaId}/incremento")
    ResponseEntity<CarritoVista> incrementarLinea(@PathVariable long lineaId,
            HttpServletRequest peticion, HttpServletResponse respuesta) {
        return cambiado(peticion, respuesta, servicio.incrementar(propietario(peticion, respuesta), lineaId));
    }

    @PostMapping("/lineas/{lineaId}/decremento")
    ResponseEntity<CarritoVista> decrementarLinea(@PathVariable long lineaId,
            HttpServletRequest peticion, HttpServletResponse respuesta) {
        return cambiado(peticion, respuesta, servicio.decrementar(propietario(peticion, respuesta), lineaId));
    }

    @PutMapping("/lineas/{lineaId}/cantidad")
    ResponseEntity<CarritoVista> cambiarCantidad(@PathVariable long lineaId, @Valid @RequestBody NuevaCantidad nueva,
            HttpServletRequest peticion, HttpServletResponse respuesta) {
        return cambiado(peticion, respuesta, servicio.cambiarCantidad(propietario(peticion, respuesta), lineaId, nueva.cantidad()));
    }

    @DeleteMapping("/lineas/{lineaId}")
    ResponseEntity<CarritoVista> quitarLinea(@PathVariable long lineaId,
            HttpServletRequest peticion, HttpServletResponse respuesta) {
        return cambiado(peticion, respuesta, servicio.quitar(propietario(peticion, respuesta), lineaId));
    }

    /**
     * La cuenta, si hay sesión: entonces no se usa ninguna cookie {@code CARRITO} (FR-010). Si no, el
     * visitante de la cookie; si la petición no trae una cookie válida, se emite una nueva.
     */
    Propietario propietario(HttpServletRequest peticion, HttpServletResponse respuesta) {
        var cliente = sesiones.actual();
        if (cliente.isPresent()) {
            return new Propietario.Cuenta(cliente.get().id());
        }
        String token = cookie.leer(peticion).orElseGet(() -> {
            String nuevo = cookie.nuevo();
            cookie.escribir(respuesta, nuevo);
            return nuevo;
        });
        return new Propietario.Visitante(CookieCarrito.hash(token));
    }

    /**
     * Respuesta de una operación que ha cambiado el carrito. Si es de un visitante, reemite su cookie
     * con los 30 días completos (004, research R1): la cookie dura lo mismo que el carrito.
     */
    private ResponseEntity<CarritoVista> cambiado(HttpServletRequest peticion, HttpServletResponse respuesta,
            CarritoVista carrito) {
        if (sesiones.actual().isEmpty()) {
            cookie.leer(peticion).ifPresent(token -> cookie.escribir(respuesta, token));
        }
        return sinCache(carrito);
    }

    static ResponseEntity<CarritoVista> sinCache(CarritoVista carrito) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(carrito);
    }
}
