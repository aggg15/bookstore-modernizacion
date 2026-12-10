package bookstore.carrito.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de «añadir al carrito»: solo el libro y la cantidad; nunca importes (constitución IV). */
public record NuevaLinea(
        @NotNull(message = "Indica el libro.") @Min(value = 1, message = "Indica el libro.") Long libroId,
        @NotNull(message = NuevaCantidad.MENSAJE) @Min(value = 1, message = NuevaCantidad.MENSAJE)
                @Max(value = 99, message = NuevaCantidad.MENSAJE) Integer cantidad) {}
