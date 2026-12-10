package bookstore.catalogo.ficha.dto;

import bookstore.catalogo.api.Referencia;
import java.util.List;

/**
 * Ficha de un libro (contracts/ficha-libro.openapi.yaml, {@code FichaLibro}). Autores y categoría usan la
 * {@link Referencia} de 001 ({@code {id, nombre}}), que es la forma que fija el contrato.
 */
public record FichaLibroDto(
        long id,
        String titulo,
        String isbn,
        String descripcion,
        Referencia categoria,
        List<Referencia> autores,
        String idioma,
        String paginas,
        String publicado,
        String portada,
        ImportesDto importes,
        ValoracionDto valoracion,
        long numComentarios,
        long numResenas) {}
