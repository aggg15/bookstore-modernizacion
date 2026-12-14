package bookstore.catalogo.ficha.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de «valorar»: un entero de 1 a 5 (RULE-011, FR-019). */
public record NuevaValoracion(
        @NotNull(message = NuevaValoracion.MENSAJE) @Min(value = 1, message = NuevaValoracion.MENSAJE)
                @Max(value = 5, message = NuevaValoracion.MENSAJE) Integer valor) {

    public static final String MENSAJE = "Elige una valoración entera de 1 a 5.";
}
