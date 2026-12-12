package bookstore.catalogo.ficha.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de «publicar un comentario»: solo el texto; la fecha y el autor los pone el servidor (RULE-012). */
public record NuevoComentario(
        @NotBlank(message = NuevoComentario.MENSAJE) @Size(max = 10_000, message = NuevoComentario.MENSAJE)
                String texto) {

    public static final String MENSAJE = "Escribe un comentario de 1 a 10.000 caracteres.";
}
