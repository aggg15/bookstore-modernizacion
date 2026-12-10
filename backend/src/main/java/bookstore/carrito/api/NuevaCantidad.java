package bookstore.carrito.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de «cambiar cantidad» (FR-011). */
public record NuevaCantidad(
        @NotNull(message = MENSAJE) @Min(value = 1, message = MENSAJE) @Max(value = 99, message = MENSAJE)
                Integer cantidad) {

    public static final String MENSAJE = "Debe ser un número entero entre 1 y 99.";
}
