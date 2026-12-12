package bookstore.carrito;

import bookstore.carrito.api.Credenciales;
import bookstore.carrito.api.EstadoSesion;
import bookstore.carrito.api.ResultadoSesion;
import bookstore.comun.errores.CredencialesIncorrectas;
import bookstore.comun.identidad.Autenticacion;
import bookstore.comun.identidad.Cliente;
import bookstore.comun.identidad.Sesiones;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sesión del cliente (004, contracts/sesion.openapi.yaml). Está en Carrito porque iniciar sesión combina
 * carritos (D18). Los nombres de los métodos son los {@code operationId} del contrato.
 */
@RestController
@RequestMapping("/api/sesion")
class SesionControlador {

    private final Autenticacion autenticacion;
    private final Sesiones sesiones;
    private final CombinacionCarritos combinacion;
    private final CookieCarrito cookieCarrito;

    SesionControlador(Autenticacion autenticacion, Sesiones sesiones, CombinacionCarritos combinacion,
            CookieCarrito cookieCarrito) {
        this.autenticacion = autenticacion;
        this.sesiones = sesiones;
        this.combinacion = combinacion;
        this.cookieCarrito = cookieCarrito;
    }

    @GetMapping
    ResponseEntity<EstadoSesion> obtenerSesion() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new EstadoSesion(sesiones.actual().map(Cliente::nombreUsuario).orElse(null)));
    }

    /**
     * Comprueba las credenciales (un fallo cuenta para el bloqueo aunque no se combine nada), combina el
     * carrito de visitante de este navegador con el de la cuenta y abre una sesión nueva. La cookie
     * {@code CARRITO} se caduca: su carrito ya está en la cuenta (research R6).
     */
    @PostMapping
    ResponseEntity<ResultadoSesion> iniciarSesion(@Valid @RequestBody Credenciales credenciales,
            HttpServletRequest peticion, HttpServletResponse respuesta) {
        Cliente cliente = autenticacion.autenticar(credenciales.usuario(), credenciales.contrasena())
                .orElseThrow(CredencialesIncorrectas::new);
        CombinacionCarritos.Resultado combinado =
                combinacion.combinar(cookieCarrito.leer(peticion).map(CookieCarrito::hash), cliente.id());
        sesiones.iniciar(peticion, respuesta, cliente);
        cookieCarrito.borrar(respuesta);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ResultadoSesion(cliente.nombreUsuario(), combinado.carrito(), combinado.avisos()));
    }

    /**
     * Cierra la sesión (FR-009, research R7): borra la sesión y caduca {@code SESION} y {@code CARRITO}.
     * El navegador queda como un visitante nuevo; el carrito de la cuenta se conserva.
     */
    @DeleteMapping
    ResponseEntity<Void> cerrarSesion(HttpServletRequest peticion, HttpServletResponse respuesta) {
        sesiones.cerrar(peticion, respuesta);
        cookieCarrito.borrar(respuesta);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
